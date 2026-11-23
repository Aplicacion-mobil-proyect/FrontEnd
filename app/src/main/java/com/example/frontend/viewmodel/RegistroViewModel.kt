package com.example.frontend.viewmodel

import com.example.frontend.util.Notificaciones
import android.app.Application
import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.frontend.database.AppDatabase
import com.example.frontend.network.ApiException
import com.example.frontend.repository.Sincronizador
import com.example.frontend.repository.UsuarioRepository
import com.example.frontend.model.Roles
import kotlinx.coroutines.launch

class RegistroViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UsuarioRepository(AppDatabase.getDatabase(application).usuarioDao())

    // Campos del formulario
    var nombre by mutableStateOf("")
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var confirmar by mutableStateOf("")
    var rol by mutableStateOf(Roles.TURISTA)

    // Errores por campo
    var errorNombre by mutableStateOf<String?>(null)
    var errorEmail by mutableStateOf<String?>(null)
    var errorPassword by mutableStateOf<String?>(null)
    var errorConfirmar by mutableStateOf<String?>(null)
    var errorGeneral by mutableStateOf<String?>(null)

    var cargando by mutableStateOf(false)
    var registroExitoso by mutableStateOf(false)

    fun cambiarNombre(v: String) { nombre = v.take(60); errorNombre = null }
    fun cambiarEmail(v: String) { email = v.take(80); errorEmail = null; errorGeneral = null }
    fun cambiarPassword(v: String) { password = v.take(40); errorPassword = null }
    fun cambiarConfirmar(v: String) { confirmar = v.take(40); errorConfirmar = null }
    fun cambiarRol(v: String) { rol = v }

    /** Valida todos los campos y marca los errores. Devuelve true si el formulario es válido. */
    private fun validar(): Boolean {
        val n = nombre.trim()
        errorNombre = when {
            n.isEmpty() -> "Ingresa tu nombre"
            n.length < 3 -> "Mínimo 3 caracteres"
            else -> null
        }
        val correo = email.trim()
        errorEmail = when {
            correo.isEmpty() -> "Ingresa tu correo"
            !Patterns.EMAIL_ADDRESS.matcher(correo).matches() -> "El correo no tiene un formato válido"
            else -> null
        }
        errorPassword = when {
            password.isEmpty() -> "Ingresa una contraseña"
            password.length < 6 -> "Mínimo 6 caracteres"
            else -> null
        }
        errorConfirmar = if (confirmar != password) "Las contraseñas no coinciden" else null
        return listOf(errorNombre, errorEmail, errorPassword, errorConfirmar).all { it == null }
    }

    fun registrar() {
        if (cargando || !validar()) return
        errorGeneral = null
        cargando = true

        viewModelScope.launch {
            try {
                // POST /api/auth/register: el backend crea la cuenta (con la contraseña encriptada)
                // y devuelve el token, así queda con la sesión iniciada igual que después de un login
                val usuario = repository.registrar(getApplication(), nombre, email, password, rol)
                // Notificación "Cuenta creada": el backend confirmó que guardó al usuario
                Notificaciones.usuarioGuardado(getApplication(), usuario.nombre, esNuevo = true)
                Sincronizador(getApplication()).todo()     // baja los recintos y eventos a la base local
                registroExitoso = true
            } catch (e: ApiException) {
                // El backend responde "Ya existe una cuenta con ese correo" cuando el correo está usado
                if (e.message.orEmpty().contains("correo", ignoreCase = true)) errorEmail = e.message
                else errorGeneral = e.message
            } finally {
                cargando = false
            }
        }
    }
}
