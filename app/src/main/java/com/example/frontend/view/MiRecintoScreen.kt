package com.example.frontend.view

import com.example.frontend.view.components.tipoRecintoTexto
import com.example.frontend.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.aspectRatio
import com.example.frontend.view.components.ImagenRecinto
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.frontend.model.Horario
import com.example.frontend.navigation.Rutas
import com.example.frontend.util.FechasUtil
import com.example.frontend.view.components.BotonActualizar
import com.example.frontend.view.components.PatEstadoChip
import com.example.frontend.view.components.textoDiaEspecial
import com.example.frontend.view.components.PatScaffold
import com.example.frontend.view.components.PatUiContent
import com.example.frontend.viewmodel.MiRecintoViewModel
import com.example.frontend.repository.ResultadoSync
import com.example.frontend.repository.Sincronizador
import com.example.frontend.session.Sesion
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext

@Composable
fun MiRecintoScreen(navController: NavController, vm: MiRecintoViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val snack = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Al abrir, actualiza la copia local con los datos del backend
    LaunchedEffect(Unit) {
        if (Sincronizador(context).todo() == ResultadoSync.SESION_VENCIDA) {
            Sesion.cerrar(context)
            navController.navigate(Rutas.LOGIN) { popUpTo(navController.graph.id) { inclusive = true } }
        }
    }

    // Es la pantalla de inicio del encargado: sin flecha atrás, con acceso a su perfil (y cerrar sesión)
    PatScaffold(
        titulo = stringResource(R.string.mi_recinto),
        snackbarHostState = snack,
        acciones = {
            BotonActualizar(onSesionVencida = {
                Sesion.cerrar(context)
                navController.navigate(Rutas.LOGIN) { popUpTo(navController.graph.id) { inclusive = true } }
            })
            IconButton(onClick = { navController.navigate(Rutas.PERFIL) }) {
                Icon(Icons.Filled.Person, contentDescription = stringResource(R.string.mi_perfil))
            }
        }
    ) { padding ->
        PatUiContent(state, Modifier.padding(padding)) { data ->
            val r = data.recinto
            Column(
                Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ImagenRecinto(r.id, r.nombre, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                Text(r.nombre, style = MaterialTheme.typography.headlineSmall)
                Text("${tipoRecintoTexto(r.tipo)} · ${r.comuna}", style = MaterialTheme.typography.bodyMedium)
                Text(r.direccion, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PatEstadoChip(r.estado)
                Text(r.descripcion, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp))

                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text(stringResource(R.string.horarios), style = MaterialTheme.typography.titleMedium)
                BloqueHorarios(data.horarios)

                Button(onClick = { navController.navigate(Rutas.ENC_ESTADO) }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Text(stringResource(R.string.cambiar_estado))
                }
                OutlinedButton(onClick = { navController.navigate(Rutas.ENC_HORARIOS) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.editar_horarios))
                }
                OutlinedButton(onClick = { navController.navigate(Rutas.ENC_EVENTOS) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.gestionar_eventos))
                }
                OutlinedButton(onClick = { navController.navigate(Rutas.ENC_HORARIOS_ESPECIALES) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.horarios_especiales))
                }
                OutlinedButton(onClick = { navController.navigate(Rutas.ENC_GUIAS) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.disponibilidad_guias))
                }
            }
        }
    }
}

@Composable
private fun BloqueHorarios(horarios: List<Horario>) {
    val regulares = horarios.filter { !it.especial }.associateBy { it.dia }
    (1..7).forEach { dia ->
        val h = regulares[dia]
        Text(
            "${FechasUtil.nombreDia(dia)}: " + (if (h != null) "${h.apertura} – ${h.cierre}" else stringResource(R.string.cerrado)),
            style = MaterialTheme.typography.bodyMedium
        )
    }
    val hoy = FechasUtil.hoyIso()
    horarios.filter { it.especial && (it.fecha == null || it.fecha >= hoy) }.sortedBy { it.fecha ?: "9999" }.forEach {
        Text(
            "${textoDiaEspecial(it)} · ${it.descripcion.ifBlank { stringResource(R.string.horario_especial) }}: ${it.apertura} – ${it.cierre}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
