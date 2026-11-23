package com.example.frontend.network

import com.example.frontend.model.DisponibilidadGuia
import com.example.frontend.model.Evento
import com.example.frontend.model.Guia
import com.example.frontend.model.Horario
import com.example.frontend.model.Recinto
import com.example.frontend.model.Usuario

/*
 * DTOs: clases con la misma forma que el JSON que envía o recibe la API.
 * Gson las convierte solo (los nombres de los campos deben ser iguales a los del JSON).
 * "Request" = lo que la app envía. "Response" = lo que el backend responde.
 */

// ---------- Autenticación y perfil ----------
data class LoginRequest(val email: String, val password: String)

data class RegistroRequest(val nombre: String, val email: String, val password: String, val rol: String)

/** Respuesta de login, registro y perfil: el token JWT + los datos del usuario. */
data class AuthResponse(
    val token: String,
    val id: Int,
    val nombre: String,
    val email: String,
    val rol: String,
    val recintoId: Int?,
    val apodo: String?,
    val avatar: Int?
) {
    /** Convierte la respuesta en el Usuario que se guarda en Room y en la sesión (sin contraseña). */
    fun aUsuario() = Usuario(
        id = id, nombre = nombre, email = email, password = "", rol = rol,
        recintoId = recintoId, apodo = apodo, avatar = avatar ?: 0
    )
}

data class PerfilRequest(
    val nombre: String,
    val apodo: String?,
    val email: String,
    val avatar: Int,
    val passwordActual: String?,     // solo se envían para cambiar la contraseña
    val passwordNueva: String?
)

// ---------- Catálogo (datos públicos, en una sola llamada) ----------
// El backend los envía con la misma forma que las tablas de Room, por eso se usan las entidades directamente.
data class CatalogoResponse(
    val recintos: List<Recinto>,
    val horarios: List<Horario>,
    val eventos: List<Evento>,
    val guias: List<Guia>,
    val disponibilidad: List<DisponibilidadGuia>
)

/** Objeto del que solo interesa el id (ej. el recinto dentro de una visita). */
data class IdRef(val id: Int)

// ---------- Visitas ----------
data class VisitaRequest(
    val recintoId: Int,
    val fecha: String,       // "2026-11-20"
    val hora: String,        // "10:30"
    val personas: Int,
    val conGuia: Boolean,
    val guiaId: Int?         // guía elegido (null = sin guía)
)

data class VisitaResponse(
    val id: Int,
    val recinto: IdRef,
    val fecha: String,
    val hora: String,        // llega como "10:30:00"
    val personas: Int,
    val conGuia: Boolean,
    val guia: IdRef?,
    val estado: String
)

// ---------- Rutas ----------
data class RutaRequest(val nombre: String, val recintoIds: List<Int>)

data class ParadaResponse(val orden: Int, val recinto: IdRef)

data class RutaResponse(val id: Int, val nombre: String, val duracion: Int, val paradas: List<ParadaResponse>?)

// ---------- Encargado ----------
data class EstadoRequest(val estado: String)

// fecha: solo para horarios especiales ("2027-03-25")
data class HorarioRequest(
    val dia: Int, val apertura: String, val cierre: String,
    val descripcion: String = "", val fecha: String? = null
)

data class HorarioResponse(
    val id: Int,
    val dia: Int,
    val apertura: String,    // llega como "09:00:00"
    val cierre: String,
    val especial: Boolean,
    val descripcion: String?,
    val fecha: String?
)

data class EventoRequest(val titulo: String, val descripcion: String, val tipo: String, val fecha: String, val hora: String)

data class DisponibilidadRequest(val guiaId: Int, val dia: Int, val inicio: String, val fin: String)

/** El backend manda las horas con segundos ("10:30:00"); la app usa "10:30". */
fun String.horaCorta(): String = take(5)
