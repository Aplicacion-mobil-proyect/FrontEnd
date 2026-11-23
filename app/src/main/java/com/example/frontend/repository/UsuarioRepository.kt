package com.example.frontend.repository

import android.content.Context
import com.example.frontend.dao.UsuarioDao
import com.example.frontend.model.Usuario
import com.example.frontend.network.ApiService
import com.example.frontend.network.AuthResponse
import com.example.frontend.network.LoginRequest
import com.example.frontend.network.PerfilRequest
import com.example.frontend.network.RegistroRequest
import com.example.frontend.network.RetrofitClient
import com.example.frontend.network.llamarApi
import com.example.frontend.session.Sesion
import kotlinx.coroutines.flow.Flow

/*
 * Cuentas de usuario. El login, el registro y la edición del perfil se hacen contra el backend
 * (las contraseñas viven encriptadas en el servidor, la app nunca las guarda).
 * Si la llamada falla, llamarApi lanza ApiException con el mensaje para mostrar.
 */
class UsuarioRepository(
    private val usuarioDao: UsuarioDao,
    private val api: ApiService = RetrofitClient.api
) {
    /** POST /api/auth/login. Deja la sesión iniciada y devuelve el usuario. */
    suspend fun login(context: Context, email: String, password: String): Usuario {
        val respuesta = llamarApi { api.login(LoginRequest(email.trim().lowercase(), password)) }
        return iniciarSesion(context, respuesta)
    }

    /** POST /api/auth/register. La cuenta nueva queda con la sesión iniciada. */
    suspend fun registrar(context: Context, nombre: String, email: String, password: String, rol: String): Usuario {
        val respuesta = llamarApi { api.registrar(RegistroRequest(nombre.trim(), email.trim().lowercase(), password, rol)) }
        return iniciarSesion(context, respuesta)
    }

    /** PUT /api/perfil. El backend devuelve los datos nuevos y un token nuevo. */
    suspend fun actualizarPerfil(context: Context, datos: PerfilRequest): Usuario {
        val respuesta = llamarApi { api.actualizarPerfil(datos) }
        return iniciarSesion(context, respuesta)
    }

    /** Guarda el token y el usuario en la sesión, y una copia del usuario en Room (para el Perfil). */
    private suspend fun iniciarSesion(context: Context, respuesta: AuthResponse): Usuario {
        val usuario = respuesta.aUsuario()
        Sesion.guardar(context, usuario, respuesta.token)
        usuarioDao.guardar(usuario)
        return usuario
    }

    suspend fun buscarPorId(id: Int): Usuario? = usuarioDao.buscarPorId(id)

    // ---------- Lecturas para el Perfil (Flow: la pantalla se actualiza sola) ----------
    fun observarUsuario(id: Int): Flow<Usuario?> = usuarioDao.observarPorId(id)
    fun contarFavoritos(usuarioId: Int): Flow<Int> = usuarioDao.contarFavoritos(usuarioId)
    fun contarVisitas(usuarioId: Int): Flow<Int> = usuarioDao.contarVisitas(usuarioId)
    fun contarRutas(usuarioId: Int): Flow<Int> = usuarioDao.contarRutas(usuarioId)
}
