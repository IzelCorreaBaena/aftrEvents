package com.example.aftrevents.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// Un único esquema oscuro, sin color dinámico: así la app siempre
// tiene los colores del mockup, sea cual sea el fondo del móvil.
private val EsquemaAftr = darkColorScheme(
    primary = Lima,
    onPrimary = Fondo,
    background = Fondo,
    onBackground = Texto,
    surface = Superficie,
    onSurface = Texto,
    surfaceVariant = Superficie2,
    onSurfaceVariant = TextoSecundario,
    surfaceContainer = BarraInferior,   // color de la NavigationBar
    outline = Borde,
    error = Rojo
)

@Composable
fun AftrEventsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EsquemaAftr,
        typography = Typography,
        content = content
    )
}
