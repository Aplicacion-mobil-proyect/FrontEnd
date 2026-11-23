package com.example.frontend.view.components

import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.frontend.R
import com.example.frontend.repository.ResultadoSync
import com.example.frontend.repository.Sincronizador
import kotlinx.coroutines.launch

/**
 * Botón "Actualizar": vuelve a bajar los datos del backend a la base local.
 * Mientras trabaja muestra un círculo de carga; al terminar avisa con un mensaje corto.
 * Si el token venció llama a [onSesionVencida] para volver al Login.
 */
@Composable
fun BotonActualizar(onSesionVencida: () -> Unit) {
    val context = LocalContext.current
    val alcance = rememberCoroutineScope()           // para lanzar la corrutina al tocar el botón
    var actualizando by remember { mutableStateOf(false) }
    val textoOk = stringResource(R.string.datos_actualizados)
    val textoSinConexion = stringResource(R.string.sin_conexion_servidor)

    IconButton(
        enabled = !actualizando,
        onClick = {
            alcance.launch {
                actualizando = true
                val resultado = Sincronizador(context).todo()
                actualizando = false
                when (resultado) {
                    ResultadoSync.OK -> Toast.makeText(context, textoOk, Toast.LENGTH_SHORT).show()
                    ResultadoSync.SIN_CONEXION -> Toast.makeText(context, textoSinConexion, Toast.LENGTH_LONG).show()
                    ResultadoSync.SESION_VENCIDA -> onSesionVencida()
                }
            }
        }
    ) {
        if (actualizando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        else Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.actualizar))
    }
}
