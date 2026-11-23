package com.example.frontend.session

import android.content.Context
import com.example.frontend.model.Usuario

/*
 * Guarda el usuario que inició sesión en SharedPreferences,
 * así la sesión sigue activa aunque se cierre la app.
 * También guarda el token JWT que entrega el backend al iniciar sesión:
 * RetrofitClient lo envía en cada petición para identificar al usuario.
 *
 * Uso:  val usuario = Sesion.obtener(context)   // null si nadie inició sesión
 */
object Sesion {

    private const val ARCHIVO = "sesion"

    /** Token en memoria para que RetrofitClient lo lea rápido. Se carga en obtener() y guardar(). */
    @Volatile
    var token: String? = null
        private set

    /** Si [nuevoToken] es null se mantiene el token que ya estaba guardado. */
    fun guardar(context: Context, usuario: Usuario, nuevoToken: String? = null) {
        val prefs = context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)
        val tokenFinal = nuevoToken ?: prefs.getString("token", null)
        token = tokenFinal
        prefs.edit()
            .putString("token", tokenFinal)
            .putInt("id", usuario.id)
            .putString("nombre", usuario.nombre)
            .putString("email", usuario.email)
            .putString("rol", usuario.rol)
            .putInt("recintoId", usuario.recintoId ?: -1)
            .putString("apodo", usuario.apodo)
            .putInt("avatar", usuario.avatar)
            .apply()
    }

    fun obtener(context: Context): Usuario? {
        val prefs = context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)
        val id = prefs.getInt("id", -1)
        if (id == -1) return null
        token = prefs.getString("token", null)

        val recintoId = prefs.getInt("recintoId", -1)
        return Usuario(
            id = id,
            nombre = prefs.getString("nombre", "") ?: "",
            email = prefs.getString("email", "") ?: "",
            password = "",                       // la contraseña no se guarda en la sesión
            rol = prefs.getString("rol", "") ?: "",
            recintoId = if (recintoId == -1) null else recintoId,
            apodo = prefs.getString("apodo", null),
            avatar = prefs.getInt("avatar", 0)
        )
    }

    fun cerrar(context: Context) {
        token = null
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
