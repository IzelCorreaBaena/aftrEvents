package com.example.aftrevents.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import java.io.File

// Cartel del evento: imagen del archivo en [ruta] o, si no hay o falla, las 4 primeras letras del nombre.
// El tamano y el recorte (clip) los decide quien lo llama mediante [modifier].
@Composable
fun CartelImagen(ruta: String, nombreEvento: String, modifier: Modifier = Modifier) {
    var fallo by remember(ruta) { mutableStateOf(false) }

    if (ruta.isBlank() || fallo) {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(nombreEvento.take(4).uppercase(), style = MaterialTheme.typography.labelSmall)
        }
    } else {
        AsyncImage(
            model = File(ruta),
            contentDescription = nombreEvento,
            modifier = modifier,
            contentScale = ContentScale.Crop,
            onError = { fallo = true }
        )
    }
}
