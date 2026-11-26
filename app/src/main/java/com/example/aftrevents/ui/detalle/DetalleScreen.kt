package com.example.aftrevents.ui.detalle

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aftrevents.AftrApplication
import com.example.aftrevents.data.local.Evento
import com.example.aftrevents.R
import com.example.aftrevents.ui.theme.AftrEventsTheme

@Composable
fun DetalleScreen(
    eventoId: Long,
    onVolver: () -> Unit,
    onEditar: () -> Unit
) {
    val app = LocalContext.current.applicationContext as AftrApplication
    val vm: DetalleViewModel = viewModel(factory = DetalleViewModel.factory(app.repository, eventoId))
    val evento by vm.evento.collectAsStateWithLifecycle()

    DetalleContent(
        evento = evento,
        onVolver = onVolver,
        onEditar = onEditar,
        onComprar = vm::comprar,
        onBorrar = { vm.borrar(alTerminar = onVolver) }
    )
}

@Composable
fun DetalleContent(
    evento: Evento?,
    onVolver: () -> Unit,
    onEditar: () -> Unit,
    onComprar: () -> Unit,
    onBorrar: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        DetalleCuerpo(evento, onVolver, onEditar, onComprar, onBorrar)
    }
}

@Composable
private fun DetalleCuerpo(
    evento: Evento?,
    onVolver: () -> Unit,
    onEditar: () -> Unit,
    onComprar: () -> Unit,
    onBorrar: () -> Unit
) {
    // Estado de la propia pantalla (si el diálogo está abierto), no de los datos
    var confirmarBorrado by remember { mutableStateOf(false) }

    val e = evento
    if (e == null) {
        // Evento borrado o id que no existe
        Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.evento_no_encontrado))
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Barra superior: volver, editar y borrar
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onVolver) {
                Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.cd_volver))
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onEditar) {
                Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.cd_editar))
            }
            IconButton(onClick = { confirmarBorrado = true }) {
                Icon(
                    painterResource(R.drawable.ic_delete),
                    stringResource(R.string.cd_borrar),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }

        // Contenido con scroll
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Cartel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = e.nombre.take(4).uppercase(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(e.nombre, style = MaterialTheme.typography.headlineSmall)

            if (e.descripcion.isNotBlank()) {
                Text(
                    text = e.descripcion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FilaDato(R.drawable.ic_calendar, e.fecha)
            FilaDato(R.drawable.ic_schedule, stringResource(R.string.evento_horario, e.horaInicio, e.horaFin))
            FilaDato(R.drawable.ic_place, e.lugar)

            if (e.soloMayores18) {
                Text(
                    text = stringResource(R.string.check_mayores_18),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Line-up: una fila de texto por artista
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.detalle_line_up),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    e.lineUp.lines().filter { it.isNotBlank() }.forEach { artista ->
                        Text(artista.trim(), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            if (e.entradasCompradas > 0) {
                Text(
                    text = pluralStringResource(R.plurals.entradas_compradas, e.entradasCompradas, e.entradasCompradas),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Pie: precio + comprar
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.precio_desde, e.precioDesde),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = onComprar) {
                Text(stringResource(R.string.accion_comprar))
            }
        }
    }

    if (confirmarBorrado) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text(stringResource(R.string.borrar_titulo)) },
            text = { Text(stringResource(R.string.borrar_texto)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmarBorrado = false
                    onBorrar()
                }) {
                    Text(stringResource(R.string.accion_borrar), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarBorrado = false }) {
                    Text(stringResource(R.string.accion_cancelar))
                }
            }
        )
    }
}

// Fila icono + texto (fecha, hora, lugar)
@Composable
private fun FilaDato(@DrawableRes icono: Int, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painterResource(icono),
            contentDescription = null,   // el texto de al lado ya lo describe
            tint = MaterialTheme.colorScheme.primary
        )
        Text(texto, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
    }
}

@Preview
@Composable
private fun DetallePreview() {
    AftrEventsTheme {
        DetalleContent(
            evento = Evento(
                id = 1,
                nombre = "Afterdark · Xmas Edition",
                descripcion = "Fiesta de Navidad hasta el amanecer.",
                fecha = "2026-12-19",
                horaInicio = "23:00",
                horaFin = "06:00",
                lugar = "Sala Apolo",
                lineUp = "DJ Uno\nDJ Dos\nDJ Tres",
                precioDesde = 15.0,
                aforo = 300,
                entradasCompradas = 2,
                imagen = ""
            ),
            onVolver = {}, onEditar = {}, onComprar = {}, onBorrar = {}
        )
    }
}
