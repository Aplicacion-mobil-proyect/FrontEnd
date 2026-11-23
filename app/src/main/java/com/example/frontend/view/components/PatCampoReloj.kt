package com.example.frontend.view.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.frontend.R
import com.example.frontend.util.FechasUtil
import java.util.Locale

/**
 * Campo de hora libre que abre un reloj (formularios del encargado: eventos, horarios y guías).
 * Para "Planificar visita" se usa PatCampoHora, que solo ofrece horas en que el recinto está abierto.
 * Campo de hora que abre un reloj para elegirla. Muestra la hora como HH:mm (24 horas).
 * Funciona igual que PatCampoFecha: no se escribe a mano, se toca y se elige.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatCampoReloj(
    valor: String,
    onHoraElegida: (String) -> Unit,
    etiqueta: String,
    error: String?,
    modifier: Modifier = Modifier
) {
    var mostrar by remember { mutableStateOf(false) }

    // La capa transparente de encima recibe el toque: así abre aunque el campo sea de solo lectura
    // (arreglo de Estefano: con interactionSource el toque a veces no llegaba)
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = valor,
            onValueChange = {},               // no se escribe a mano: se elige en el reloj
            readOnly = true,
            label = { Text(etiqueta) },
            placeholder = { Text("HH:mm") },
            trailingIcon = {
                IconButton(onClick = { mostrar = true }) {
                    Icon(Icons.Filled.Schedule, contentDescription = stringResource(R.string.elegir_hora))
                }
            },
            isError = error != null,
            supportingText = if (error != null) { { Text(error) } } else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Box(
            Modifier.matchParentSize().clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { mostrar = true }
        )
    }

    if (mostrar) {
        // El reloj parte en la hora que ya tenía el campo; si está vacío, en las 10:00
        val valida = FechasUtil.horaValida(valor)
        val estado = rememberTimePickerState(
            initialHour = if (valida) valor.take(2).toInt() else 10,
            initialMinute = if (valida) valor.takeLast(2).toInt() else 0,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { mostrar = false },
            title = { Text(etiqueta) },
            text = { TimePicker(state = estado) },
            confirmButton = {
                TextButton(onClick = {
                    // 9 horas 5 minutos -> "09:05"
                    onHoraElegida(String.format(Locale.US, "%02d:%02d", estado.hour, estado.minute))
                    mostrar = false
                }) { Text(stringResource(R.string.aceptar)) }
            },
            dismissButton = { TextButton(onClick = { mostrar = false }) { Text(stringResource(R.string.cancelar)) } }
        )
    }
}
