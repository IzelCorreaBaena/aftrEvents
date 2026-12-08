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
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.example.aftrevents.ui.compra.CompraScreen
import com.example.aftrevents.ui.rrpp.AccesoRrppScreen
import com.example.aftrevents.ui.rrpp.PanelRrppScreen
import com.example.aftrevents.ui.rrpp.RrppEventoScreen
import com.example.aftrevents.ui.rrpp.RrppScreen
import com.example.aftrevents.ui.rrpp.escaner.EscanerScreen
import com.example.aftrevents.ui.tramos.TramosScreen
import com.example.aftrevents.ui.organizador.ZonaOrganizador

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


            composable(
                route = Pantalla.Detalle.ruta,
                arguments = listOf(navArgument("eventoId") { type = NavType.LongType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getLong("eventoId") ?: 0L
                DetalleScreen(
                    eventoId = id,
                    onVolver = { navController.volver() },
                    onEditar = { navController.navigate(Pantalla.Formulario.crearRuta(id)) },
                    onComprar = { navController.navigate(Pantalla.Compra.crearRuta(id)) },
                    onGestionarRrpp = { navController.navigate(Pantalla.RrppEvento.crearRuta(id)) }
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
                ZonaOrganizador(onCancelar = { navController.volver() }) {
                    FormularioScreen(
                        eventoId = if (id == -1L) null else id,
                        onTerminar = { navController.volver() }
                    )
                }
            }

            composable(Pantalla.Entradas.ruta) {
                EntradasScreen(onEventoClick = { id -> navController.navigate(Pantalla.Detalle.crearRuta(id)) })
            }

            composable(
                route = Pantalla.Compra.ruta,
                arguments = listOf(navArgument("eventoId") { type = NavType.LongType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getLong("eventoId") ?: 0L
                CompraScreen(
                    eventoId = id,
                    onVolver = { navController.volver() },
                    onCompraCompletada = {
                        navController.navigate(Pantalla.Entradas.ruta) {
                            popUpTo(navController.graph.findStartDestination().id)
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Pantalla.Rrpp.ruta) {
                RrppScreen(
                    onAcceso = { navController.navigate(Pantalla.AccesoRrpp.ruta) },
                    onGestionarEvento = { id -> navController.navigate(Pantalla.RrppEvento.crearRuta(id)) }
                )
            }

            composable(Pantalla.AccesoRrpp.ruta) {
                AccesoRrppScreen(
                    alEntrar = { rrppId ->
                        navController.navigate(Pantalla.PanelRrpp.crearRuta(rrppId)) {
                            // El acceso no debe quedar en la pila: atrás desde el panel no vuelve al login
                            popUpTo(Pantalla.AccesoRrpp.ruta) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = Pantalla.PanelRrpp.ruta,
                arguments = listOf(navArgument("rrppId") { type = NavType.LongType })
            ) { backStackEntry ->
                val rrppId = backStackEntry.arguments?.getLong("rrppId") ?: 0L
                PanelRrppScreen(
                    rrppId = rrppId,
                    onEscanear = { eventoId, rrpp ->
                        navController.navigate(Pantalla.Escaner.crearRuta(rrppId = rrpp, eventoId = eventoId))
                    },
                    onGestionarTramos = { eventoId -> navController.navigate(Pantalla.Tramos.crearRuta(eventoId)) },
                    onVolver = { navController.volver() }
                )
            }

            composable(
                route = Pantalla.RrppEvento.ruta,
                arguments = listOf(navArgument("eventoId") { type = NavType.LongType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getLong("eventoId") ?: 0L
                ZonaOrganizador(onCancelar = { navController.volver() }) {
                    RrppEventoScreen(
                        eventoId = id,
                        onVolver = { navController.volver() },
                        onGestionarTramos = { eventoId -> navController.navigate(Pantalla.Tramos.crearRuta(eventoId)) }
                    )
                }
            }

            composable(
                route = Pantalla.Escaner.ruta,
                arguments = listOf(
                    navArgument("rrppId") { type = NavType.LongType },
                    navArgument("eventoId") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                EscanerScreen(
                    eventoId = backStackEntry.arguments?.getLong("eventoId") ?: 0L,
                    rrppId = backStackEntry.arguments?.getLong("rrppId") ?: 0L,
                    onVolver = { navController.volver() }
                )
            }

            composable(
                route = Pantalla.Tramos.ruta,
                arguments = listOf(navArgument("eventoId") { type = NavType.LongType })
            ) { backStackEntry ->
                ZonaOrganizador(onCancelar = { navController.volver() }) {
                    TramosScreen(
                        eventoId = backStackEntry.arguments?.getLong("eventoId") ?: 0L,
                        onVolver = { navController.volver() }
                    )
                }
            }
        }
    }
}

// Vuelve atrás solo si hay una pantalla debajo: si el usuario pulsa dos veces
// "Volver" o "Guardar" muy rápido, no se saca también la cartelera (pantalla en blanco).
private fun NavHostController.volver() {
    if (previousBackStackEntry != null) popBackStack()
}
