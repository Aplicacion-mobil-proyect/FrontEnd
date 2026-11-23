package com.example.frontend.repository

import com.example.frontend.dao.PatrimonioDao
import com.example.frontend.model.Evento
import com.example.frontend.model.EstadosRecinto
import com.example.frontend.model.EstadosVisita
import com.example.frontend.model.Favorito
import com.example.frontend.model.Guia
import com.example.frontend.model.Horario
import com.example.frontend.model.Visita
import com.example.frontend.model.Ruta
import com.example.frontend.network.ApiException
import com.example.frontend.network.ApiService
import com.example.frontend.network.EstadoRequest
import com.example.frontend.network.EventoRequest
import com.example.frontend.network.HorarioRequest
import com.example.frontend.network.RetrofitClient
import com.example.frontend.network.RutaRequest
import com.example.frontend.network.VisitaRequest
import com.example.frontend.network.exigirExito
import com.example.frontend.network.horaCorta
import com.example.frontend.network.llamarApi
import com.example.frontend.util.FechasUtil
import com.example.frontend.util.TIPOS_EVENTO
import kotlin.coroutines.cancellation.CancellationException

/*
 * Lecturas: salen de Room (la copia local que mantiene el Sincronizador).
 * Escrituras: primero se envían a la API; si el backend acepta, se guardan también en Room.
 * Las escrituras devuelven Result con un mensaje claro si falla la validación, la API o la conexión.
 */
class PatrimonioRepository(
    private val dao: PatrimonioDao,
    private val api: ApiService = RetrofitClient.api
) {

    private inline fun <T> intentar(bloque: () -> T): Result<T> = try {
        Result.success(bloque())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // ---- lecturas (Flow: la UI se actualiza sola) ----
    fun eventosDesde(desde: String) = dao.observarEventosDesde(desde)
    fun evento(id: Int) = dao.observarEvento(id)
    fun eventosDeRecinto(recintoId: Int) = dao.observarEventosDeRecinto(recintoId)
    suspend fun obtenerEvento(id: Int) = dao.obtenerEvento(id)
    fun recinto(id: Int) = dao.observarRecinto(id)
    fun horarios(recintoId: Int) = dao.observarHorarios(recintoId)
    suspend fun horariosRegulares(recintoId: Int) = dao.horariosRegulares(recintoId)
    fun favoritos(usuarioId: Int) = dao.observarFavoritos(usuarioId)
    fun idsFavoritos(usuarioId: Int) = dao.observarIdsFavoritos(usuarioId)
    fun visitas(usuarioId: Int) = dao.observarVisitas(usuarioId)

    fun recintos() = dao.observarRecintos()
    fun rutas(usuarioId: Int) = dao.observarRutas(usuarioId)
    suspend fun obtenerRuta(id: Int, usuarioId: Int) = dao.obtenerRuta(id, usuarioId)
    suspend fun paradasDeRuta(rutaId: Int) = dao.paradasDeRuta(rutaId)

    /** Guías que atienden el recinto ese día/hora y que no tienen otra visita que se cruce con esta. */
    suspend fun guiasDisponibles(recintoId: Int, fecha: String, dia: Int, hora: String): List<Guia> {
        // El backend sabe las visitas de TODOS los usuarios; la copia local solo tiene las propias.
        try {
            return llamarApi { api.guiasDisponibles(recintoId, fecha, hora) }
        } catch (e: ApiException) {
            // Sin conexión: se calcula con los datos locales (el backend valida de nuevo al agendar)
        }
        val ocupados = dao.guiasOcupados(fecha, hora, dao.horaFinVisita(recintoId, hora)).toSet()
        return dao.guiasEnRecinto(recintoId, dia, hora).filter { it.id !in ocupados }
    }

    // ---- escrituras ----
    suspend fun agendarVisita(visita: Visita): Result<Long> = intentar {
        require(visita.personas in 1..100) { "La cantidad de personas no es válida" }
        require(FechasUtil.horaValida(visita.hora)) { "Hora no válida" }
        require(visita.fecha >= FechasUtil.hoyIso()) { "La fecha no puede ser anterior a hoy" }
        require(!visita.conGuia || visita.guiaId != null) { "Selecciona un guía" }
        // 1) El backend valida (horario, cupos, guía libre) y crea la visita
        val creada = llamarApi {
            api.agendarVisita(
                VisitaRequest(visita.recintoId, visita.fecha, visita.hora, visita.personas, visita.conGuia,
                    guiaId = if (visita.conGuia) visita.guiaId else null)
            )
        }
        // 2) Se guarda en Room con el id que le dio el servidor
        dao.insertarVisita(visita.copy(id = creada.id, estado = creada.estado, guiaId = creada.guia?.id))
    }

    suspend fun crearRuta(usuarioId: Int, nombre: String, recintoIds: List<Int>, duracionMin: Int): Result<Long> = intentar {
        require(nombre.trim().length in 3..40) { "El nombre debe tener entre 3 y 40 caracteres" }
        require(recintoIds.size in 2..8) { "Elige entre 2 y 8 recintos" }
        require(recintoIds.distinct().size == recintoIds.size) { "Hay recintos repetidos" }
        val creada = llamarApi { api.crearRuta(RutaRequest(nombre.trim(), recintoIds)) }
        // El backend calcula la duración; duracionMin es solo la estimación que mostró la pantalla
        dao.guardarRuta(Ruta(id = creada.id, usuarioId = usuarioId, nombre = creada.nombre, duracion = creada.duracion), recintoIds)
        creada.id.toLong()
    }

    suspend fun eliminarRuta(id: Int, usuarioId: Int): Result<Unit> = intentar {
        llamarApi { api.eliminarRuta(id) }.exigirExito()
        dao.eliminarRutaCompleta(id, usuarioId)
        Unit
    }

    suspend fun alternarFavorito(usuarioId: Int, recintoId: Int, esFavorito: Boolean): Result<Unit> = intentar {
        if (esFavorito) {
            llamarApi { api.quitarFavorito(recintoId) }.exigirExito()
            dao.quitarFavorito(usuarioId, recintoId)
        } else {
            llamarApi { api.agregarFavorito(recintoId) }.exigirExito()
            dao.agregarFavorito(Favorito(usuarioId, recintoId))
        }
        Unit
    }

    suspend fun cancelarVisita(id: Int, usuarioId: Int): Result<Unit> = intentar {
        llamarApi { api.cancelarVisita(id) }
        dao.actualizarEstadoVisita(id, usuarioId, EstadosVisita.CANCELADA)
        Unit
    }

    suspend fun cambiarEstado(recintoId: Int, estado: String): Result<Unit> = intentar {
        require(estado in EstadosRecinto.todos) { "El estado seleccionado no es válido" }
        llamarApi { api.cambiarEstado(EstadoRequest(estado)) }   // el backend sabe cuál es el recinto del encargado por el token
        dao.actualizarEstadoRecinto(recintoId, estado)
        Unit
    }

    suspend fun guardarHorarios(recintoId: Int, horarios: List<Horario>): Result<Unit> = intentar {
        require(horarios.map { it.dia }.distinct().size == horarios.size) { "Hay días repetidos" }
        horarios.forEach {
            require(it.dia in 1..7) { "Día no válido" }
            require(FechasUtil.horaValida(it.apertura) && FechasUtil.horaValida(it.cierre)) { "Hora con formato inválido" }
            require(it.cierre > it.apertura) { "El cierre debe ser posterior a la apertura" }
        }
        val guardados = llamarApi { api.reemplazarHorarios(horarios.map { HorarioRequest(it.dia, it.apertura, it.cierre) }) }
        dao.reemplazarHorariosRegulares(recintoId, guardados.filter { !it.especial }.map {
            Horario(id = it.id, recintoId = recintoId, dia = it.dia, apertura = it.apertura.horaCorta(), cierre = it.cierre.horaCorta())
        })
    }

    /** Crea (id = 0) o actualiza un evento. */
    suspend fun guardarEvento(evento: Evento): Result<Unit> = intentar {
        require(evento.titulo.isNotBlank()) { "El título es obligatorio" }
        require(evento.tipo in TIPOS_EVENTO) { "Tipo de evento no válido" }
        require(FechasUtil.horaValida(evento.hora)) { "Hora no válida" }
        val datos = EventoRequest(evento.titulo, evento.descripcion, evento.tipo, evento.fecha, evento.hora)
        if (evento.id == 0) {
            val creado = llamarApi { api.crearEvento(datos) }
            dao.insertarEvento(evento.copy(id = creado.id))
        } else {
            llamarApi { api.editarEvento(evento.id, datos) }
            dao.actualizarEvento(evento)
        }
        Unit
    }

    suspend fun eliminarEvento(id: Int, recintoId: Int): Result<Unit> = intentar {
        llamarApi { api.eliminarEvento(id) }.exigirExito()
        dao.eliminarEvento(id, recintoId)
        Unit
    }
}

fun Throwable.mensajeUsuario(): String = when (this) {
    is ApiException -> message ?: "No se pudo completar la operación"     // mensaje del backend o de conexión
    is IllegalArgumentException, is IllegalStateException -> message ?: "Operación no válida"
    else -> "Ocurrió un error inesperado. Intenta nuevamente."
}
