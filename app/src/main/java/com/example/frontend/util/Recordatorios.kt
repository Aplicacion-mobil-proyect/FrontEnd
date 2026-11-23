package com.example.frontend.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.frontend.MainActivity
import com.example.frontend.R
import java.text.SimpleDateFormat
import java.util.Locale

/*
 * Recordatorio de visita: una notificación 1 hora antes de cada visita agendada.
 *
 * Cómo funciona:
 *  1. programar() le pide a AlarmManager (el "despertador" de Android) que avise a una hora exacta.
 *  2. A esa hora Android despierta a RecordatorioReceiver, aunque la app esté cerrada.
 *  3. El receiver llama a mostrar(), que publica la notificación.
 *
 * Límite conocido: si se reinicia el celular, Android borra las alarmas;
 * se vuelven a programar la próxima vez que la app sincroniza (ver Sincronizador).
 */
object Recordatorios {

    private const val CANAL = "recordatorios_visita"
    private const val MINUTOS_ANTES = 60

    const val EXTRA_ID = "visitaId"
    const val EXTRA_TITULO = "titulo"
    const val EXTRA_TEXTO = "texto"

    /**
     * Programa el recordatorio de una visita.
     * Si falta menos de 1 hora y [avisarSiFaltaPoco] es true, la notificación se muestra de inmediato.
     */
    fun programar(
        context: Context, visitaId: Int, recintoNombre: String,
        fechaIso: String, hora: String, avisarSiFaltaPoco: Boolean = true
    ) {
        val app = context.applicationContext
        // Fecha y hora de la visita en milisegundos (null si el texto no es una fecha válida)
        val inicioVisita = (try {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse("$fechaIso $hora")?.time
        } catch (e: Exception) { null }) ?: return

        val ahora = System.currentTimeMillis()
        if (inicioVisita <= ahora) return                       // la visita ya pasó

        // Los textos se arman ahora, en el idioma elegido en la app
        val textos = IdiomaManager.envolver(app)
        val titulo = textos.getString(R.string.recordatorio_titulo)
        val texto = textos.getString(R.string.recordatorio_texto, recintoNombre, hora)

        val cuando = inicioVisita - MINUTOS_ANTES * 60_000L
        if (cuando <= ahora) {
            if (avisarSiFaltaPoco) mostrar(app, visitaId, titulo, texto)
            return
        }
        val alarmas = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // RTC_WAKEUP: hora real del reloj, y despierta el celular si está en reposo
        alarmas.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, intentAlarma(app, visitaId, titulo, texto))
    }

    /** Cancela el recordatorio (cuando se cancela la visita). */
    fun cancelar(context: Context, visitaId: Int) {
        val app = context.applicationContext
        (app.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(intentAlarma(app, visitaId, "", ""))
        (app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(visitaId)
    }

    // El id de la visita identifica la alarma: programar dos veces la misma visita no la duplica
    private fun intentAlarma(app: Context, visitaId: Int, titulo: String, texto: String): PendingIntent {
        val intent = Intent(app, RecordatorioReceiver::class.java)
            .putExtra(EXTRA_ID, visitaId)
            .putExtra(EXTRA_TITULO, titulo)
            .putExtra(EXTRA_TEXTO, texto)
        return PendingIntent.getBroadcast(
            app, visitaId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Publica la notificación. No hace nada si el usuario no dio permiso de notificaciones. */
    fun mostrar(context: Context, visitaId: Int, titulo: String, texto: String) {
        // Desde Android 13 las notificaciones necesitan permiso del usuario
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val notificaciones = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // Canal: categoría que el usuario puede silenciar desde los ajustes del celular
        notificaciones.createNotificationChannel(
            NotificationChannel(
                CANAL,
                IdiomaManager.envolver(context).getString(R.string.recordatorio_canal),
                NotificationManager.IMPORTANCE_HIGH
            )
        )
        // Al tocar la notificación se abre la app
        val abrirApp = PendingIntent.getActivity(
            context, visitaId,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notificacion = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(abrirApp)
            .setAutoCancel(true)                 // se borra al tocarla
            .build()
        notificaciones.notify(visitaId, notificacion)
    }
}

/** Android lo ejecuta a la hora de la alarma, aunque la app esté cerrada. Está registrado en el AndroidManifest. */
class RecordatorioReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Recordatorios.mostrar(
            context,
            intent.getIntExtra(Recordatorios.EXTRA_ID, 0),
            intent.getStringExtra(Recordatorios.EXTRA_TITULO).orEmpty(),
            intent.getStringExtra(Recordatorios.EXTRA_TEXTO).orEmpty()
        )
    }
}
