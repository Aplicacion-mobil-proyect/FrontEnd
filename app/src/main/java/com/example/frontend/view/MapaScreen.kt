package com.example.frontend.view

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.frontend.R
import com.example.frontend.model.EstadosRecinto
import com.example.frontend.model.Recinto
import com.example.frontend.navigation.Destinos
import com.example.frontend.util.UbicacionUtil
import com.example.frontend.view.components.ImagenRecinto
import com.example.frontend.view.components.PatEstadoChip
import com.example.frontend.view.components.PatScaffold
import com.example.frontend.view.components.PatUiContent
import com.example.frontend.view.components.tipoRecintoTexto
import com.example.frontend.viewmodel.MapaViewModel
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import java.io.File

// Identificación de la app ante los servidores de OpenStreetMap (regla de uso de sus mapas)
private const val USER_AGENT_MAPA = "RedPatrimonialSantiago/1.0 (Android; proyecto academico Duoc UC)"

private fun colorEstado(estado: String) = when (estado) {
    EstadosRecinto.ABIERTO -> Color(0xFF2E7D32)
    EstadosRecinto.CERRADO -> Color(0xFFC62828)
    EstadosRecinto.EN_CELEBRACION -> Color(0xFFEF9A00)
    else -> Color.Gray
}

/*
 * Mapa real de OpenStreetMap (librería osmdroid): gratis y sin API key.
 * Cada recinto es un marcador del color de su estado. Al tocarlo aparece una tarjeta abajo con "Ver ficha".
 * MapView es una vista clásica de Android (no Compose), por eso se dibuja dentro de AndroidView.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapaScreen(navController: NavController, vm: MapaViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    val snack = remember { SnackbarHostState() }
    val context = LocalContext.current
    var seleccionado by remember { mutableStateOf<Recinto?>(null) }
    var miUbicacion by remember { mutableStateOf<GeoPoint?>(null) }
    val textoMiUbicacion = stringResource(R.string.mi_ubicacion)

    // Configuración que pide OpenStreetMap: identificar la app y dónde guardar los mapas descargados
    val mapa = remember { crearMapa(context) }

    // El mapa necesita saber cuándo la pantalla se pausa o se reanuda (para no gastar batería)
    val ciclo = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(ciclo) {
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_RESUME -> mapa.onResume()
                Lifecycle.Event.ON_PAUSE -> mapa.onPause()
                else -> {}
            }
        }
        ciclo.addObserver(observador)
        onDispose {
            ciclo.removeObserver(observador)
            mapa.onDetach()
        }
    }

    // Botón "mi ubicación": pide el permiso de GPS si hace falta y centra el mapa en el usuario
    fun centrarEnMi() {
        vm.miUbicacion()?.let {
            val punto = GeoPoint(it.latitude, it.longitude)
            miUbicacion = punto
            mapa.controller.animateTo(punto, 16.0, 800L)
        }
    }
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r.values.any { it }) centrarEnMi()
    }

    PatScaffold(stringResource(R.string.mapa_patrimonial), snack, onVolver = { navController.popBackStack() }) { padding ->
        PatUiContent(state, Modifier.padding(padding)) { recintos ->
            Box(Modifier.fillMaxSize()) {
                AndroidView(
                    factory = { mapa },
                    modifier = Modifier.fillMaxSize(),
                    // update se ejecuta cada vez que cambian los recintos o la ubicación: redibuja los marcadores
                    update = { m ->
                        m.overlays.removeAll { it is Marker }
                        recintos.forEach { r ->
                            m.overlays.add(Marker(m).apply {
                                position = GeoPoint(r.latitud, r.longitud)
                                title = r.nombre
                                icon = iconoMarcador(context, colorEstado(r.estado))
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                setOnMarkerClickListener { _, _ ->
                                    seleccionado = r
                                    m.controller.animateTo(position)
                                    true
                                }
                            })
                        }
                        miUbicacion?.let { punto ->
                            m.overlays.add(Marker(m).apply {
                                position = punto
                                title = textoMiUbicacion
                                icon = iconoMarcador(context, Color(0xFF1E5A7A))
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            })
                        }
                        // La primera vez, encuadra todos los recintos en la pantalla
                        if (m.tag == null && recintos.isNotEmpty()) {
                            m.tag = "encuadrado"
                            val puntos = recintos.map { GeoPoint(it.latitud, it.longitud) }
                            m.addOnFirstLayoutListener { _, _, _, _, _ ->
                                m.zoomToBoundingBox(BoundingBox.fromGeoPointsSafe(puntos), false, 120)
                            }
                        }
                        m.invalidate()
                    }
                )

                // Leyenda de colores arriba a la izquierda
                Card(Modifier.align(Alignment.TopStart).padding(12.dp)) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Leyenda(colorEstado(EstadosRecinto.ABIERTO), stringResource(R.string.abierto))
                        Leyenda(colorEstado(EstadosRecinto.CERRADO), stringResource(R.string.cerrado))
                        Leyenda(colorEstado(EstadosRecinto.EN_CELEBRACION), stringResource(R.string.en_celebracion))
                    }
                }

                // Botón para centrar el mapa en el usuario
                SmallFloatingActionButton(
                    onClick = {
                        val concedido = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                            PackageManager.PERMISSION_GRANTED ||
                            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                            PackageManager.PERMISSION_GRANTED
                        if (concedido) centrarEnMi()
                        else pedirPermiso.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    },
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                ) {
                    Icon(Icons.Filled.MyLocation, contentDescription = textoMiUbicacion)
                }

                // Tarjeta del recinto elegido
                seleccionado?.let { r ->
                    Card(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp)) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            ImagenRecinto(r.id, r.nombre, Modifier.size(72.dp))
                            Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(r.nombre, style = MaterialTheme.typography.titleMedium)
                                Text("${tipoRecintoTexto(r.tipo)} · ${r.comuna}", style = MaterialTheme.typography.bodySmall)
                                PatEstadoChip(r.estado)
                                Button(onClick = { navController.navigate(Destinos.ficha(r.id)) }) {
                                    Text(stringResource(R.string.ver_ficha))
                                }
                            }
                            IconButton(onClick = { seleccionado = null }, modifier = Modifier.align(Alignment.Top)) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cancelar))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Crea el MapView de OpenStreetMap centrado en la Plaza de Armas. */
private fun crearMapa(context: Context): MapView {
    Configuration.getInstance().apply {
        // OpenStreetMap bloquea ("Access blocked") las apps que no se identifican con un nombre propio.
        // "com.example.frontend" es el nombre genérico de plantilla, así que se usa uno único de la app.
        userAgentValue = USER_AGENT_MAPA
        osmdroidBasePath = File(context.cacheDir, "osmdroid")      // carpeta privada: no pide permiso de almacenamiento
        osmdroidTileCache = File(osmdroidBasePath, "tiles")
    }
    return MapView(context).apply {
        setTileSource(TileSourceFactory.MAPNIK)                    // mapa estándar de OpenStreetMap
        setMultiTouchControls(true)                                // zoom con dos dedos
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT)
        controller.setZoom(14.0)
        controller.setCenter(GeoPoint(UbicacionUtil.PLAZA_LAT, UbicacionUtil.PLAZA_LNG))
        overlays.add(CopyrightOverlay(context))                    // crédito "© OpenStreetMap contributors"
    }
}

/** Marcador (ic_marcador) pintado del color indicado. */
private fun iconoMarcador(context: Context, color: Color): Drawable? =
    ContextCompat.getDrawable(context, R.drawable.ic_marcador)?.mutate()?.apply { setTint(color.toArgb()) }

@Composable
private fun Leyenda(color: Color, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("● ", color = color, style = MaterialTheme.typography.bodyMedium)
        Text(texto, style = MaterialTheme.typography.bodySmall)
    }
}
