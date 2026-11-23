package com.example.frontend.view.components

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import com.example.frontend.navigation.Rutas
import com.example.frontend.viewmodel.InicioViewModel

/**
 * Reacciona al estado del InicioViewModel: muestra el mensaje de "Actualizar"
 * y vuelve al Login si la sesión venció. Lo usan la Home y "Mi recinto".
 */
@Composable
fun EfectosInicio(vm: InicioViewModel, navController: NavController) {
    val context = LocalContext.current
    val texto = vm.mensaje?.let { context.getString(it) }

    LaunchedEffect(texto) {
        if (texto != null) {
            Toast.makeText(context, texto, Toast.LENGTH_SHORT).show()
            vm.mensajeMostrado()
        }
    }
    LaunchedEffect(vm.sesionVencida) {
        if (vm.sesionVencida) {
            navController.navigate(Rutas.LOGIN) { popUpTo(navController.graph.id) { inclusive = true } }
        }
    }
}
