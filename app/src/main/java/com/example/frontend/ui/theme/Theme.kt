package com.example.frontend.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.frontend.model.EstadosRecinto
import com.example.frontend.util.TemaManager

/** Arma el esquema claro de Material 3 con los colores de la paleta elegida. */
private fun esquemaClaro(p: Paleta) = lightColorScheme(
    primary = p.primario,
    onPrimary = Color.White,
    primaryContainer = p.primarioContenedor,
    onPrimaryContainer = p.enPrimarioContenedor,
    secondary = p.secundario,
    onSecondary = Color.White,
    secondaryContainer = p.secundarioContenedor,
    onSecondaryContainer = p.enSecundarioContenedor,
    tertiary = Piedra,
    background = p.fondo,
    onBackground = TextoPrincipal,
    surface = p.fondo,
    onSurface = TextoPrincipal,
    onSurfaceVariant = TextoSecundario,   // textos secundarios y etiquetas de los campos
    outline = Borde                       // borde de los OutlinedTextField
)

/** Esquema oscuro: fondo oscuro y, como color principal, el tono claro de la paleta elegida. */
private fun esquemaOscuro(p: Paleta) = darkColorScheme(
    primary = p.primarioContenedor,
    onPrimary = p.enPrimarioContenedor,
    primaryContainer = p.primario,
    onPrimaryContainer = Color.White,
    secondary = p.secundarioContenedor,
    onSecondary = p.enSecundarioContenedor,
    secondaryContainer = p.secundario,
    onSecondaryContainer = Color.White,
    tertiary = PiedraClaro,
    background = FondoOscuro,
    onBackground = Color(0xFFEDE0DD),
    surface = FondoOscuro,
    onSurface = Color(0xFFEDE0DD),
    surfaceVariant = Color(0xFF2E2729),      // tarjetas y bloques sobre el fondo
    onSurfaceVariant = Color(0xFFD0C4C1),
    outline = Color(0xFF9A8E8B)
)

/**
 * Tema de la app. No sigue el modo del celular ni usa colores dinámicos:
 * la paleta y el modo oscuro los elige el usuario en el Perfil (ver TemaManager).
 */
@Composable
fun FrontEndTheme(
    darkTheme: Boolean = TemaManager.modoOscuro,     // interruptor "Modo oscuro" del Perfil
    paleta: Paleta = TemaManager.paletaActual,   // la que eligió el usuario en el Perfil
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) esquemaOscuro(paleta) else esquemaClaro(paleta),
        typography = Typography
    ) {
        // Surface pinta el fondo y le da a los textos el color "onSurface" por defecto
        Surface(color = MaterialTheme.colorScheme.background, content = content)
    }
}

/** Color asociado a cada estado de recinto. Úsenlo en mapa, ficha y pantallas de encargado. */
fun colorEstado(estado: String): Color = when (estado) {
    EstadosRecinto.ABIERTO -> EstadoAbierto
    EstadosRecinto.CERRADO -> EstadoCerrado
    EstadosRecinto.EN_CELEBRACION -> EstadoCelebracion
    else -> Piedra
}

/** Texto legible de cada estado. */
fun textoEstado(estado: String): String = when (estado) {
    EstadosRecinto.ABIERTO -> "Abierto"
    EstadosRecinto.CERRADO -> "Cerrado"
    EstadosRecinto.EN_CELEBRACION -> "En celebración"
    else -> estado
}
