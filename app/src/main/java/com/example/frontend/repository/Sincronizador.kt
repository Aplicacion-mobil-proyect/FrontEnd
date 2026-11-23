package com.example.frontend.repository

import android.content.Context
import com.example.frontend.database.AppDatabase
import com.example.frontend.model.EstadosVisita
import com.example.frontend.model.Favorito
import com.example.frontend.model.Ruta
import com.example.frontend.model.RutaParada
import com.example.frontend.model.Visita
import com.example.frontend.network.ApiException
import com.example.frontend.network.ApiService
import com.example.frontend.network.RetrofitClient
import com.example.frontend.network.horaCorta
import com.example.frontend.network.llamarApi
import com.example.frontend.session.Sesion
import com.example.frontend.util.Recordatorios
import kotlinx.coroutines.flow.first

enum class ResultadoSync { OK, SIN_CONEXION, SESION_VENCIDA }

/*
 * Trae los datos del backend y los guarda en Room.
 *
 * Idea general de la app conectada:
 *   - El backend (MySQL) es la fuente de la verdad.
 *   - Room es una copia local: las pantallas siguen leyendo de Room con Flow,
 *     así se actualizan solas y se pueden ver aunque se corte la conexión.
 *   - Cada cambio (favorito, visita, estado del recinto...) primero se envía a la API
 *     y, si el backend lo acepta, se guarda también en Room.
 */
class Sincronizador(context: Context, private val api: ApiService = RetrofitClient.api) {

    private val app = context.applicationContext
    private val db = AppDatabase.getDatabase(app)

    /** Datos públicos: recintos, horarios, eventos, guías y su disponibilidad. */
    suspend fun catalogo() {
        val c = llamarApi { api.catalogo() }
        db.patrimonioDao().reemplazarCatalogo(c.recintos, c.horarios, c.eventos, c.guias, c.disponibilidad)
    }

    /** Datos del usuario logueado: su perfil, favoritos, visitas y rutas. No hace nada si no hay sesión. */
    suspend fun datosUsuario() {
        val sesion = Sesion.obtener(app) ?: return

        // Perfil: refresca nombre, apodo y avatar, y de paso comprueba que el token siga siendo válido
        val perfil = llamarApi { api.perfil() }
        val usuario = perfil.aUsuario()
        db.usuarioDao().guardar(usuario)
        Sesion.guardar(app, usuario, perfil.token)

        val favoritos = llamarApi { api.favoritos() }.map { Favorito(usuario.id, it.id) }
        val visitas = llamarApi { api.misVisitas() }.map {
            Visita(
                id = it.id, usuarioId = usuario.id, recintoId = it.recinto.id,
                fecha = it.fecha, hora = it.hora.horaCorta(), personas = it.personas,
                conGuia = it.conGuia, guiaId = it.guia?.id, estado = it.estado
            )
        }
        val rutasApi = llamarApi { api.misRutas() }
        val rutas = rutasApi.map { Ruta(id = it.id, usuarioId = usuario.id, nombre = it.nombre, duracion = it.duracion) }
        val paradas = rutasApi.flatMap { r ->
            r.paradas.orEmpty().map { RutaParada(rutaId = r.id, orden = it.orden, recintoId = it.recinto.id) }
        }
        db.patrimonioDao().reemplazarDatosUsuario(sesion.id, favoritos, visitas, rutas, paradas)

        // Vuelve a programar los recordatorios de las visitas agendadas (Android los borra si se reinicia el celular).
        // avisarSiFaltaPoco = false: aquí no se muestra nada de inmediato, solo se dejan las alarmas futuras.
        val nombres = db.patrimonioDao().observarRecintos().first().associate { it.id to it.nombre }
        visitas.filter { it.estado == EstadosVisita.AGENDADA }.forEach { v ->
            Recordatorios.programar(app, v.id, nombres[v.recintoId] ?: "", v.fecha, v.hora, avisarSiFaltaPoco = false)
        }
    }

    /** Sincroniza todo. Nunca lanza excepción: devuelve qué pasó para que la pantalla decida. */
    suspend fun todo(): ResultadoSync = try {
        catalogo()
        datosUsuario()
        ResultadoSync.OK
    } catch (e: ApiException) {
        if (e.sesionVencida) ResultadoSync.SESION_VENCIDA else ResultadoSync.SIN_CONEXION
    }
}
