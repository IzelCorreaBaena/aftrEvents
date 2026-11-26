package com.example.aftrevents.ui.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable

import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.aftrevents.ui.cartelera.CarteleraScreen
import com.example.aftrevents.ui.entradas.EntradasScreen
import com.example.aftrevents.ui.formulario.FormularioScreen
import com.example.aftrevents.ui.detalle.DetalleScreen
import com.example.aftrevents.ui.rrpp.RrppScreen

@Composable
fun AftrApp() {
    val navController = rememberNavController()
    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route
    val mostrarBarra = itemsBarra.any { it.pantalla.ruta == rutaActual }

    Scaffold(
        bottomBar = { if (mostrarBarra) AftrBottomBar(navController, rutaActual) }
    ) {padding ->
        NavHost(
            navController = navController,
            startDestination = Pantalla.Cartelera.ruta,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding)) {

            composable(Pantalla.Cartelera.ruta) { CarteleraScreen(
                onEventoClick = {id -> navController.navigate(Pantalla.Detalle.crearRuta(id))},
                onCrearEvento = { navController.navigate(Pantalla.Formulario.crearRuta()) }
            ) }

            // Detalle: recibe el id del evento en la ruta (detalle/7)
            composable(
                route = Pantalla.Detalle.ruta,
                arguments = listOf(navArgument("eventoId") { type = NavType.LongType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getLong("eventoId") ?: 0L
                DetalleScreen(
                    eventoId = id,
                    onVolver = { navController.volver() },
                    onEditar = { navController.navigate(Pantalla.Formulario.crearRuta(id)) }
                )
            }

            composable(
                route = Pantalla.Formulario.ruta,
                listOf(navArgument("eventoId") {
                    type = NavType.LongType
                    defaultValue = -1L })) {
                backStackEntry ->
                val id = backStackEntry.arguments?.getLong("eventoId") ?: -1L
                // -1 significa "crear": al formulario le llega null
                FormularioScreen(
                    eventoId = if (id == -1L) null else id,
                    onTerminar = { navController.volver() }
                )
            }

            composable(Pantalla.Entradas.ruta) {
                EntradasScreen(onEventoClick = { id -> navController.navigate(Pantalla.Detalle.crearRuta(id)) })
            }

            composable(Pantalla.Rrpp.ruta) { RrppScreen() }
        }
    }
}

// Vuelve atrás solo si hay una pantalla debajo: si el usuario pulsa dos veces
// "Volver" o "Guardar" muy rápido, no se saca también la cartelera (pantalla en blanco).
private fun NavHostController.volver() {
    if (previousBackStackEntry != null) popBackStack()
}
