package com.example.frontend.network

import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** Error de una llamada a la API, con un mensaje listo para mostrar al usuario. */
class ApiException(mensaje: String, val codigo: Int = 0) : Exception(mensaje) {
    /** true si el backend rechazó el token (venció o no es válido). */
    val sesionVencida: Boolean get() = codigo == 401
}

/**
 * Ejecuta una llamada a la API y convierte cualquier falla en ApiException:
 *  - HttpException: el backend respondió con error (400, 401, 403, 404...).
 *  - IOException: no hubo respuesta (sin internet, servidor apagado o dirección incorrecta).
 */
suspend fun <T> llamarApi(llamada: suspend () -> T): T = try {
    llamada()
} catch (e: HttpException) {
    throw ApiException(mensajeDeError(e.code(), e.response()?.errorBody()?.string()), e.code())
} catch (e: IOException) {
    throw ApiException("No se pudo conectar con el servidor. Revisa tu conexión a internet.")
} catch (e: JsonParseException) {
    throw ApiException("El servidor envió una respuesta que la app no entiende.")
}

/** Para los endpoints sin datos de respuesta (Response<Unit>): lanza ApiException si no resultó. */
fun Response<Unit>.exigirExito() {
    if (!isSuccessful) throw ApiException(mensajeDeError(code(), errorBody()?.string()), code())
}

/** El backend responde los errores como { "mensaje": "...", "detalle": { "campo": "..." } }. */
private fun mensajeDeError(codigo: Int, cuerpo: String?): String {
    if (codigo == 401) return "Tu sesión venció. Vuelve a iniciar sesión."
    if (codigo == 403) return "No tienes permiso para esta acción."
    val delServidor = try {
        val json = JsonParser.parseString(cuerpo.orEmpty()).asJsonObject
        // Si hay errores por campo, se muestra el primero (es más claro que "Datos inválidos")
        val detalle = json.get("detalle")?.takeIf { it.isJsonObject }?.asJsonObject
        detalle?.entrySet()?.firstOrNull()?.value?.asString ?: json.get("mensaje")?.asString
    } catch (e: Exception) {
        null
    }
    return delServidor ?: "El servidor respondió con un error ($codigo)."
}
