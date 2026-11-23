package com.example.frontend.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.frontend.R
import com.example.frontend.model.Usuario
import com.example.frontend.repository.ResultadoSync
import com.example.frontend.repository.Sincronizador
import com.example.frontend.session.Sesion
import kotlinx.coroutines.launch

/*
 * ViewModel de las pantallas de inicio (Home del turista/colegio y "Mi recinto" del encargado).
 * Se encarga de sincronizar con el backend: la pantalla solo llama a sincronizar()
 * y observa el estado (actualizando, mensaje, sesionVencida).
 */
class InicioViewModel(application: Application) : AndroidViewModel(application) {

    private val sincronizador = Sincronizador(application)

    /** Usuario con la sesión iniciada (para el saludo y el avatar). */
    var usuario by mutableStateOf<Usuario?>(Sesion.obtener(application))
        private set

    var actualizando by mutableStateOf(false)
        private set

    /** Texto para mostrar en un Toast (id de R.string), o null. */
    var mensaje by mutableStateOf<Int?>(null)
        private set

    /** true si el backend rechazó el token: la pantalla debe volver al Login. */
    var sesionVencida by mutableStateOf(false)
        private set

    init {
        sincronizar(avisar = false)      // al abrir la pantalla, en silencio
    }

    /** Baja los datos del backend a Room. Con [avisar] = true muestra "Datos actualizados" o el error. */
    fun sincronizar(avisar: Boolean = true) {
        if (actualizando) return
        actualizando = true
        viewModelScope.launch {
            when (sincronizador.todo()) {
                ResultadoSync.OK -> if (avisar) mensaje = R.string.datos_actualizados
                ResultadoSync.SIN_CONEXION -> if (avisar) mensaje = R.string.sin_conexion_servidor
                ResultadoSync.SESION_VENCIDA -> {
                    Sesion.cerrar(getApplication())
                    sesionVencida = true
                }
            }
            usuario = Sesion.obtener(getApplication())   // por si cambió el nombre, apodo o avatar
            actualizando = false
        }
    }

    fun mensajeMostrado() { mensaje = null }
}
