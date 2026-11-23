package com.example.frontend.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.frontend.MainActivity
import com.example.frontend.R

/*
 * Notificación de "usuario guardado": se muestra cuando el backend confirma
 * que se creó la cuenta (registro) o que se guardaron los cambios del perfil.
 */
object Notificaciones {

    private const val CANAL_CUENTA = "cuenta_usuario"
    private const val ID_USUARIO_GUARDADO = 1001    // fijo: una notificación nueva reemplaza a la anterior

    /** [esNuevo] = true al registrarse; false al editar el perfil. */
    fun usuarioGuardado(context: Context, nombre: String, esNuevo: Boolean) {
        val app = context.applicationContext

        // Desde Android 13 hay que tener permiso; si el usuario no lo dio, no se muestra nada
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        // Textos en el idioma elegido en la app
        val textos = IdiomaManager.envolver(app)
        val titulo = textos.getString(if (esNuevo) R.string.notif_cuenta_creada else R.string.notif_perfil_guardado)
        val texto = textos.getString(if (esNuevo) R.string.notif_cuenta_creada_texto else R.string.notif_perfil_guardado_texto, nombre)

        val gestor = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // Canal: categoría que el usuario puede silenciar desde los ajustes del celular
        gestor.createNotificationChannel(
            NotificationChannel(CANAL_CUENTA, textos.getString(R.string.notif_canal_cuenta), NotificationManager.IMPORTANCE_DEFAULT)
        )
        // Al tocarla se abre la app
        val abrirApp = PendingIntent.getActivity(
            app, ID_USUARIO_GUARDADO,
            Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notificacion = NotificationCompat.Builder(app, CANAL_CUENTA)
            .setSmallIcon(android.R.drawable.ic_menu_save)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(abrirApp)
            .setAutoCancel(true)
            .build()
        gestor.notify(ID_USUARIO_GUARDADO, notificacion)
    }
}
