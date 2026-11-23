package com.example.frontend.view

import com.example.frontend.view.components.PatCampoHora
import com.example.frontend.util.FechasUtil
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import com.example.frontend.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.aspectRatio
import com.example.frontend.view.components.ImagenRecinto
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.frontend.navigation.Rutas
import com.example.frontend.view.components.PatCampo
import com.example.frontend.view.components.PatCampoFecha
import com.example.frontend.view.components.PatEstadoChip
import com.example.frontend.view.components.PatHorarios
import com.example.frontend.view.components.PatMensajes
import com.example.frontend.view.components.PatScaffold
import com.example.frontend.view.components.PatUiContent
import com.example.frontend.viewmodel.PlanificarVisitaViewModel

@Composable
fun PlanificarVisitaScreen(navController: NavController, vm: PlanificarVisitaViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val snack = remember { SnackbarHostState() }
    PatMensajes(vm.mensaje, snack, vm::mensajeMostrado)

    // Recordatorio: desde Android 13 hay que pedir permiso para mostrar notificaciones
    val context = LocalContext.current
    val pedirNotificaciones = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pedirNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Visita agendada: va a stringResource(R.string.mis_visitas) y saca este formulario del historial
    LaunchedEffect(vm.agendada) {
        if (vm.agendada) {
            navController.navigate(Rutas.MIS_VISITAS) {
                popUpTo(Rutas.PLANIFICAR_VISITA) { inclusive = true }
            }
        }
    }

    PatScaffold(stringResource(R.string.planificar_visita), snack, onVolver = { navController.popBackStack() }) { padding ->
        PatUiContent(state, Modifier.padding(padding)) { data ->
            val r = data.recinto
            Column(
                Modifier.padding(horizontal = 20.dp, vertical = 12.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ImagenRecinto(r.id, r.nombre, Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                Text(r.nombre, style = MaterialTheme.typography.titleLarge)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PatEstadoChip(r.estado)
                    Text(stringResource(R.string.visita_de_min, r.duracionVisita), style = MaterialTheme.typography.bodySmall)
                }

                Text(stringResource(R.string.horario_atencion), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                PatHorarios(data.horarios)

                HorizontalDivider(Modifier.padding(vertical = 8.dp))

                PatCampoFecha(
                    valor = vm.fecha,
                    error = vm.errorFecha,
                    diasAtencion = data.horarios.filter { !it.especial }.map { it.dia }.toSet(),
                    maxDiasAnticipacion = PlanificarVisitaViewModel.MAX_DIAS_ANTICIPACION,
                    onFechaElegida = { vm.cambiarFecha(it); vm.cambiarHora("") }   // al cambiar la fecha se borra la hora
                )
                // Horario del recinto para la fecha elegida (null si aún no hay fecha o ese día no atiende)
                val fechaIso = FechasUtil.ddMmYyyyAIso(vm.fecha)
                val tramo = fechaIso?.let { iso ->
                    val dia = FechasUtil.diaSemanaIso(iso)
                    data.horarios.firstOrNull { !it.especial && it.dia == dia }
                }
                // Selector de Estefano: solo ofrece horas entre la apertura y (cierre - duración de la visita)
                PatCampoHora(
                    valor = vm.hora,
                    error = vm.errorHora,
                    fechaIso = fechaIso,
                    apertura = tramo?.apertura,
                    cierre = tramo?.cierre,
                    duracionMin = r.duracionVisita,
                    onHoraElegida = vm::cambiarHora
                )
                PatCampo(
                    vm.personas, vm::cambiarPersonas,
                    stringResource(R.string.cantidad_personas, vm.minPersonas, vm.maxPersonas),
                    vm.errorPersonas, teclado = KeyboardType.Number
                )

                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.quiero_guia), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = vm.conGuia, onCheckedChange = { vm.cambiarConGuia(it) })
                }

                if (vm.conGuia) {
                    when {
                        vm.buscandoGuias -> CircularProgressIndicator(Modifier.padding(8.dp))
                        vm.guias.isNotEmpty() -> Column(Modifier.selectableGroup()) {
                            Text(stringResource(R.string.guias_disponibles), style = MaterialTheme.typography.labelLarge)
                            vm.guias.forEach { g ->
                                Row(
                                    Modifier.fillMaxWidth()
                                        .selectable(selected = vm.guiaId == g.id, onClick = { vm.elegirGuia(g.id) }, role = Role.RadioButton)
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = vm.guiaId == g.id, onClick = null)
                                    Column(Modifier.padding(start = 12.dp)) {
                                        Text(g.nombre, style = MaterialTheme.typography.bodyLarge)
                                        Text(g.idiomas, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        else -> Text(
                            stringResource(R.string.esperando_fecha_hora),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    vm.errorGuia?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }

                Text(
                    stringResource(R.string.recordatorio_aviso),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Button(
                    onClick = { vm.agendar(data) },
                    enabled = !vm.guardando,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp)
                ) {
                    if (vm.guardando) CircularProgressIndicator(Modifier.padding(2.dp)) else Text(stringResource(R.string.agendar_visita))
                }
            }
        }
    }
}
