package com.example.frontend.view

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.frontend.R
import com.example.frontend.model.EstadosRecinto
import com.example.frontend.navigation.Destinos
import com.example.frontend.view.components.ImagenRecinto
import com.example.frontend.view.components.PatEstadoChip
import com.example.frontend.view.components.PatScaffold
import com.example.frontend.view.components.PatUiContent
import com.example.frontend.view.components.etiquetaEstadoRecinto
import com.example.frontend.view.components.tipoRecintoTexto
import com.example.frontend.viewmodel.BuscarViewModel

/*
 * Buscador de recintos: un campo de texto (busca por nombre o comuna)
 * y tres filas de filtros (estado, comuna y tipo). Los filtros se pueden combinar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuscarScreen(navController: NavController, vm: BuscarViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val filtros by vm.filtros.collectAsState()
    val snack = remember { SnackbarHostState() }
    val hayFiltros = filtros.texto.isNotEmpty() || filtros.estado != null || filtros.comuna != null || filtros.tipo != null

    PatScaffold(stringResource(R.string.buscar_recintos), snack, onVolver = { navController.popBackStack() }) { padding ->
        PatUiContent(state, Modifier.padding(padding)) { resultado ->
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {

                // ---------- Campo de búsqueda ----------
                item {
                    OutlinedTextField(
                        value = filtros.texto,
                        onValueChange = { vm.cambiarTexto(it) },
                        placeholder = { Text(stringResource(R.string.buscar_placeholder)) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (filtros.texto.isNotEmpty()) {
                                IconButton(onClick = { vm.cambiarTexto("") }) {
                                    Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.limpiar_filtros))
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // ---------- Filtros ----------
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilaFiltros(
                            titulo = stringResource(R.string.filtro_estado),
                            opciones = EstadosRecinto.todos,
                            seleccion = filtros.estado,
                            etiqueta = { etiquetaEstadoRecinto(it) },
                            onCambio = { vm.cambiarEstado(it) }
                        )
                        FilaFiltros(
                            titulo = stringResource(R.string.filtro_comuna),
                            opciones = resultado.comunas,
                            seleccion = filtros.comuna,
                            etiqueta = { it },
                            onCambio = { vm.cambiarComuna(it) }
                        )
                        FilaFiltros(
                            titulo = stringResource(R.string.filtro_tipo),
                            opciones = resultado.tipos,
                            seleccion = filtros.tipo,
                            etiqueta = { tipoRecintoTexto(it) },
                            onCambio = { vm.cambiarTipo(it) }
                        )
                    }
                }

                // ---------- Cantidad de resultados ----------
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.n_resultados, resultado.recintos.size),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        if (hayFiltros) {
                            TextButton(onClick = { vm.limpiar() }) { Text(stringResource(R.string.limpiar_filtros)) }
                        }
                    }
                }
                if (resultado.recintos.isEmpty()) {
                    item {
                        Text(stringResource(R.string.sin_resultados), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // ---------- Resultados ----------
                items(resultado.recintos, key = { it.id }) { r ->
                    Card(onClick = { navController.navigate(Destinos.ficha(r.id)) }, modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            ImagenRecinto(r.id, r.nombre, Modifier.size(72.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(r.nombre, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${tipoRecintoTexto(r.tipo)} · ${r.comuna}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                PatEstadoChip(r.estado)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Una fila de filtros que se desliza hacia el lado: "Todos" + una opción por cada valor. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilaFiltros(
    titulo: String,
    opciones: List<String>,
    seleccion: String?,
    etiqueta: @Composable (String) -> String,
    onCambio: (String?) -> Unit
) {
    Text(titulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = seleccion == null, onClick = { onCambio(null) }, label = { Text(stringResource(R.string.todos)) })
        opciones.forEach { opcion ->
            FilterChip(
                selected = seleccion == opcion,
                // Tocar el filtro ya elegido lo quita
                onClick = { onCambio(if (seleccion == opcion) null else opcion) },
                label = { Text(etiqueta(opcion)) }
            )
        }
    }
}
