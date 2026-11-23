package com.example.frontend

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.frontend.navigation.AppNavigation
import com.example.frontend.session.Sesion
import com.example.frontend.ui.theme.FrontEndTheme
import com.example.frontend.util.IdiomaManager
import com.example.frontend.util.TemaManager

class MainActivity : ComponentActivity() {

    // Se ejecuta antes de onCreate: aplica el idioma guardado a toda la app.
    // Cuando el usuario cambia el idioma, SelectorIdioma llama a recreate() y esto vuelve a correr.
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(IdiomaManager.envolver(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Carga en memoria el token guardado, para que las llamadas a la API vayan autenticadas.
        // Los datos ya no se crean en la app: se bajan del backend (ver SplashScreen y Sincronizador).
        Sesion.obtener(this)

        // Lee la paleta de colores guardada antes de dibujar
        TemaManager.cargar(this)

        setContent {
            // Íconos de la barra de estado (hora, batería): claros en modo oscuro y oscuros en modo claro
            val oscuro = TemaManager.modoOscuro
            LaunchedEffect(oscuro) {
                val transparente = android.graphics.Color.TRANSPARENT
                val estilo = if (oscuro) SystemBarStyle.dark(transparente) else SystemBarStyle.light(transparente, transparente)
                enableEdgeToEdge(statusBarStyle = estilo, navigationBarStyle = estilo)
            }
            FrontEndTheme {
                AppNavigation()
            }
        }
    }
}
