package com.example.frontend.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.frontend.model.Roles
import com.example.frontend.navigation.Rutas
import com.example.frontend.repository.ResultadoSync
import com.example.frontend.repository.Sincronizador
import com.example.frontend.session.Sesion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/*
 * Decide a qué pantalla ir después del logo.
 * Mientras se ve el logo, baja los datos del backend (máximo 5 segundos);
 * si no hay conexión, la app sigue con lo que ya tenía guardado en Room.
 */
class SplashViewModel(application: Application) : AndroidViewModel(application) {

    /** Ruta de destino; null mientras sigue cargando. La pantalla navega cuando deja de ser null. */
    var destino by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            val inicio = System.currentTimeMillis()

            val resultado = withTimeoutOrNull(5_000) { Sincronizador(getApplication()).todo() }
            if (resultado == ResultadoSync.SESION_VENCIDA) {
                Sesion.cerrar(getApplication())        // el token venció: hay que iniciar sesión de nuevo
            }

            // El logo se muestra al menos 1,2 segundos aunque el servidor responda al instante
            delay((1_200 - (System.currentTimeMillis() - inicio)).coerceAtLeast(0))

            // Sin sesión -> Login. Con sesión -> pantalla de inicio según el rol.
            val usuario = Sesion.obtener(getApplication())
            destino = when {
                usuario == null -> Rutas.LOGIN
                usuario.rol == Roles.ENCARGADO -> Rutas.ENC_MI_RECINTO
                else -> Rutas.HOME
            }
        }
    }
}
