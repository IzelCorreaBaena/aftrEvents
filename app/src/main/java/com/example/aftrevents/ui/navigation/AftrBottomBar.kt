package com.example.aftrevents.ui.navigation

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController

@Composable
fun AftrBottomBar(navController: NavHostController, rutaActual: String?) {
    NavigationBar {
        itemsBarra.forEach { item ->
            NavigationBarItem(
                selected = rutaActual == item.pantalla.ruta,
                onClick = {
                    navController.navigate(item.pantalla.ruta) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(painterResource(item.icono), contentDescription
                = null) },
                label = { Text(stringResource(item.titulo)) }
            )
        }
    }
}
