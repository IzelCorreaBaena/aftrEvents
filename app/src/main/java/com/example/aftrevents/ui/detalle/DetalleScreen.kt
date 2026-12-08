package com.example.aftrevents.ui.detalle

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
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
import com.example.aftrevents.data.local.Tramo
import com.example.aftrevents.R
import com.example.aftrevents.ui.components.CartelImagen
import com.example.aftrevents.ui.organizador.rememberPuertaOrganizador
import com.example.aftrevents.ui.theme.AftrEventsTheme

@Composable
fun DetalleScreen(
    eventoId: Long,
    onVolver: () -> Unit,
    onEditar: () -> Unit,
    onComprar: () -> Unit,
    onGestionarRrpp: () -> Unit
) {
    val app = LocalContext.current.applicationContext as AftrApplication
    val vm: DetalleViewModel = viewModel(
        factory = DetalleViewModel.factory(app.repository, app.tramoRepository, app.imagenStorage, eventoId)
    )
    val evento by vm.evento.collectAsStateWithLifecycle()
    val tramos by vm.tramos.collectAsStateWithLifecycle()
    val cargando by vm.cargando.collectAsStateWithLifecycle()
    val acciones by vm.estadoAcciones.collectAsStateWithLifecycle()

    LaunchedEffect(acciones.borrado) { if (acciones.borrado) onVolver() }
    // Borrar es gestión: pide el PIN de organizador si la sesión no está abierta
    val puerta = rememberPuertaOrganizador()

    DetalleContent(
        evento = evento,
        tramos = tramos,
        onVolver = onVolver,
        onEditar = onEditar,
        onComprar = onComprar,
        onGestionarRrpp = onGestionarRrpp,
        onBorrar = { puerta.ejecutar { vm.borrar() } },
        cargando = cargando,
        errorConEntradas = acciones.errorConEntradas,
        onDescartarError = { vm.descartarError() }
    )
}

@Composable
fun DetalleContent(
    evento: Evento?,
    tramos: List<Tramo>,
    onVolver: () -> Unit,
    onEditar: () -> Unit,
    onComprar: () -> Unit,
    onGestionarRrpp: () -> Unit,
    onBorrar: () -> Unit,
    cargando: Boolean = false,
    errorConEntradas: Boolean = false,
    onDescartarError: () -> Unit = {}
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        DetalleCuerpo(evento, tramos, onVolver, onEditar, onComprar, onGestionarRrpp, onBorrar, cargando, errorConEntradas, onDescartarError)
    }
}

@Composable
private fun DetalleCuerpo(
    evento: Evento?,
    tramos: List<Tramo>,
    onVolver: () -> Unit,
    onEditar: () -> Unit,
    onComprar: () -> Unit,
    onGestionarRrpp: () -> Unit,
    onBorrar: () -> Unit,
    cargando: Boolean,
    errorConEntradas: Boolean,
    onDescartarError: () -> Unit
) {
    // Estado de la propia pantalla (si el diálogo está abierto), no de los datos
    var confirmarBorrado by remember { mutableStateOf(false) }

    val e = evento
    if (e == null) {
        // Cargando (primera emisión de Room) o evento borrado / id inexistente
        Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            if (cargando) CircularProgressIndicator()
            else Text(stringResource(R.string.evento_no_encontrado))
        }
        return
    }

    // Tramo activo: el primero (por orden) con stock
    val activo = tramos.firstOrNull { !it.agotado() }
    val todoAgotado = tramos.isNotEmpty() && activo == null

    Column(modifier = Modifier.fillMaxSize()) {
        // Barra superior: volver, RRPP, editar y borrar
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onVolver) {
                Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.cd_volver))
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onGestionarRrpp) {
                Icon(painterResource(R.drawable.ic_rrpp), stringResource(R.string.cd_gestionar_rrpp))
            }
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
            CartelImagen(
                ruta = e.imagen,
                nombreEvento = e.nombre,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(20.dp))
            )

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

            SeccionTramos(tramos, activo)

            if (e.entradasCompradas > 0) {
                Text(
                    text = pluralStringResource(R.plurals.entradas_compradas, e.entradasCompradas, e.entradasCompradas),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Pie: precio del tramo activo + comprar
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when {
                    activo != null -> stringResource(R.string.precio_euros, activo.precio)
                    todoAgotado -> stringResource(R.string.detalle_agotado)
                    else -> stringResource(R.string.detalle_sin_tramos)
                },
                style = MaterialTheme.typography.titleLarge,
                color = if (activo == null) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = onComprar, enabled = activo != null) {
                Text(stringResource(if (todoAgotado) R.string.detalle_agotado else R.string.detalle_comprar))
            }
        }
    }

    if (errorConEntradas) {
        AlertDialog(
            onDismissRequest = onDescartarError,
            title = { Text(stringResource(R.string.borrar_bloqueado_titulo)) },
            text = { Text(stringResource(R.string.borrar_bloqueado_texto)) },
            confirmButton = {
                TextButton(onClick = onDescartarError) { Text(stringResource(R.string.accion_aceptar)) }
            }
        )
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

// Lista de tramos: precio, restantes y estado
@Composable
private fun SeccionTramos(tramos: List<Tramo>, activo: Tramo?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.detalle_tramos),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (tramos.isEmpty()) {
                Text(
                    stringResource(R.string.detalle_sin_tramos),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            tramos.forEach { t ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t.nombre, style = MaterialTheme.typography.bodyLarge)
                        val estado = when {
                            t.agotado() -> stringResource(R.string.detalle_agotado)
                            t.id == activo?.id -> stringResource(R.string.tramo_activo) + " · " +
                                stringResource(R.string.tramo_restantes, t.restantes())
                            else -> stringResource(R.string.tramo_proximo)
                        }
                        Text(
                            estado,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (t.agotado()) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        stringResource(R.string.precio_euros, t.precio),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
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
            tramos = listOf(
                Tramo(id = 1, eventoId = 1, nombre = "Early bird", precio = 15.0, cantidad = 100, vendidas = 100, orden = 1),
                Tramo(id = 2, eventoId = 1, nombre = "General", precio = 20.0, cantidad = 200, vendidas = 2, orden = 2)
            ),
            onVolver = {}, onEditar = {}, onComprar = {}, onGestionarRrpp = {}, onBorrar = {}
        )
    }
}
