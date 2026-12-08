package com.example.aftrevents.ui.entradas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aftrevents.AftrApplication
import com.example.aftrevents.R
import com.example.aftrevents.data.local.Entrada
import com.example.aftrevents.data.local.EntradaConEvento
import com.example.aftrevents.data.local.EstadoEntrada
import com.example.aftrevents.data.local.Evento
import com.example.aftrevents.data.local.Tramo
import com.example.aftrevents.ui.components.QrImage
import com.example.aftrevents.ui.theme.AftrEventsTheme
import java.text.DateFormat
import java.util.Date

@Composable
fun EntradasScreen(onEventoClick: (Long) -> Unit) {
    val app = LocalContext.current.applicationContext as AftrApplication
    val vm: EntradasViewModel = viewModel(factory = EntradasViewModel.factory(app.entradaRepository))
    val entradas by vm.entradas.collectAsStateWithLifecycle()

    EntradasContent(entradas, onEventoClick)
}

@Composable
fun EntradasContent(entradas: List<EntradaConEvento>?, onEventoClick: (Long) -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (entradas == null) {
            Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (entradas.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.entradas_vacia),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = stringResource(R.string.entradas_titulo),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                items(entradas, key = { it.entrada.id }) { item ->
                    EntradaCard(item, onEventoClick = { onEventoClick(item.evento.id) })
                }
            }
        }
    }
}

@Composable
private fun EntradaCard(item: EntradaConEvento, onEventoClick: () -> Unit) {
    val (entrada, evento, tramo) = item
    val usada = entrada.estado == EstadoEntrada.USADA
    var expandida by rememberSaveable(entrada.id) { mutableStateOf(false) }

    Card(
        onClick = { expandida = !expandida },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(evento.nombre, style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.evento_fecha_lugar, evento.fecha, evento.lugar),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.mis_entradas_asistente, entrada.nombre, entrada.apellidos),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = stringResource(R.string.mis_entradas_tramo, tramo.nombre),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (usada) stringResource(R.string.mis_entradas_estado_usada)
                else stringResource(R.string.mis_entradas_estado_valida),
                style = MaterialTheme.typography.labelLarge,
                color = if (usada) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            if (usada && entrada.fechaValidacion != null) {
                val fecha = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                    .format(Date(entrada.fechaValidacion))
                Text(
                    text = stringResource(R.string.mis_entradas_validada_el, fecha),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = stringResource(R.string.mis_entradas_codigo, entrada.codigo.take(8)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (expandida) {
                QrImage(
                    codigo = entrada.codigo,
                    contentDescription = stringResource(R.string.mis_entradas_qr_desc, entrada.codigo.take(8)),
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .size(240.dp)
                        .align(Alignment.CenterHorizontally)
                        .alpha(if (usada) 0.3f else 1f)
                )
                // Codigo completo seleccionable: permite la validacion manual si falla el QR
                SelectionContainer {
                    Text(
                        text = entrada.codigo,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp).align(Alignment.CenterHorizontally)
                    )
                }
                TextButton(onClick = onEventoClick, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.mis_entradas_ver_evento))
                }
            } else {
                Text(
                    text = stringResource(R.string.mis_entradas_mostrar_qr),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Preview
@Composable
private fun EntradasPreview() {
    AftrEventsTheme {
        EntradasContent(
            entradas = listOf(
                EntradaConEvento(
                    entrada = Entrada(
                        id = 1, codigo = "123e4567-e89b-12d3-a456-426614174000", eventoId = 7, tramoId = 1,
                        nombre = "Ana", apellidos = "Pérez", documento = "12345678Z", email = "a@b.c",
                        precioPagado = 15.0, estado = EstadoEntrada.USADA,
                        fechaCompra = 0L, fechaValidacion = 1_000_000L
                    ),
                    evento = Evento(
                        id = 7, nombre = "Afterdark · Xmas Edition", descripcion = "", fecha = "2026-12-19",
                        horaInicio = "23:00", horaFin = "06:00", lugar = "Sala Apolo", lineUp = "DJ Uno",
                        precioDesde = 15.0, aforo = 300, entradasCompradas = 2, imagen = ""
                    ),
                    tramo = Tramo(id = 1, eventoId = 7, nombre = "Early", precio = 15.0, cantidad = 100)
                )
            ),
            onEventoClick = {}
        )
    }
}
