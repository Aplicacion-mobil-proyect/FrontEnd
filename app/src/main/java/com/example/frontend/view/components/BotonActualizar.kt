package com.example.frontend.view.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.frontend.R

/**
 * Botón "Actualizar". Solo dibuja: la sincronización la hace el ViewModel (InicioViewModel).
 * Mientras [actualizando] es true muestra un círculo de carga.
 */
@Composable
fun BotonActualizar(actualizando: Boolean, onClick: () -> Unit) {
    IconButton(enabled = !actualizando, onClick = onClick) {
        if (actualizando) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        else Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.actualizar))
    }
}
