package com.example.frontend.view.components

import com.example.frontend.R
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.frontend.model.Horario
import com.example.frontend.util.FechasUtil

/** Horario semanal (lunes a domingo) y, si hay, los horarios especiales. */
@Composable
fun PatHorarios(horarios: List<Horario>) {
    val regulares = horarios.filter { !it.especial }.associateBy { it.dia }
    (1..7).forEach { dia ->
        val h = regulares[dia]
        Text(
            "${FechasUtil.nombreDia(dia)}: " + (if (h != null) "${h.apertura} – ${h.cierre}" else stringResource(R.string.cerrado)),
            style = MaterialTheme.typography.bodyMedium
        )
    }
    // Horarios especiales: solo los que aún no pasan (los antiguos sin fecha se muestran siempre)
    val hoy = FechasUtil.hoyIso()
    horarios.filter { it.especial && (it.fecha == null || it.fecha >= hoy) }.sortedBy { it.fecha ?: "9999" }.forEach {
        Text(
            "${textoDiaEspecial(it)} · ${it.descripcion.ifBlank { stringResource(R.string.horario_especial) }}: ${it.apertura} – ${it.cierre}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/** Día de un horario especial: su fecha ("Jueves 25 de marzo de 2027") o, si es antiguo y no tiene, el día de la semana. */
fun textoDiaEspecial(h: Horario): String =
    h.fecha?.let { FechasUtil.isoALegible(it) } ?: FechasUtil.nombreDia(h.dia)
