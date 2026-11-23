package com.example.frontend.viewmodel

import android.app.Application
import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.frontend.R
import com.example.frontend.model.Roles
import com.example.frontend.database.AppDatabase
import com.example.frontend.network.ApiException
import com.example.frontend.repository.Sincronizador
import com.example.frontend.repository.UsuarioRepository
import kotlinx.coroutines.launch

class LoginViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = UsuarioRepository(db.usuarioDao())

    // Estado de la pantalla (Compose se redibuja cuando cambian)
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var error by mutableStateOf<Int?>(null)    // id del texto (R.string...) para que se traduzca
    var errorServidor by mutableStateOf<String?>(null)   // mensaje de conexión o del backend
    var cargando by mutableStateOf(false)
    var loginExitoso by mutableStateOf(false)
    var esEncargado by mutableStateOf(false)    // decide si después del login va a "Mi recinto" o a Home

    fun cambiarEmail(valor: String) {
        email = valor
        error = null
        errorServidor = null
    }

    fun cambiarPassword(valor: String) {
        password = valor
        error = null
        errorServidor = null
    }

    fun login() {
        if (cargando) return
        errorServidor = null
        // 1. Validaciones del formulario
        if (email.isBlank() || password.isBlank()) {
            error = R.string.error_login_vacio
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            error = R.string.error_correo_formato
            return
        }

        // 2. Llamada al backend (en una corrutina, para no bloquear la pantalla)
        cargando = true
        viewModelScope.launch {
            try {
                // POST /api/auth/login: si las credenciales son correctas devuelve el token y el usuario
                val usuario = repository.login(getApplication(), email, password)
                esEncargado = usuario.rol == Roles.ENCARGADO
                // Baja recintos, eventos, favoritos, visitas y rutas a la base local
                Sincronizador(getApplication()).todo()
                loginExitoso = true
            } catch (e: ApiException) {
                // 400 = el backend rechazó el correo o la contraseña. Otro código = problema de conexión o servidor.
                if (e.codigo == 400) error = R.string.error_login_incorrecto
                else errorServidor = e.message
            } finally {
                cargando = false                        // pase lo que pase, el botón vuelve a habilitarse
            }
        }
    }
}
