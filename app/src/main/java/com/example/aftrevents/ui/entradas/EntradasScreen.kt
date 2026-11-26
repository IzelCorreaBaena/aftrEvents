package com.example.aftrevents.ui.entradas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aftrevents.AftrApplication
import com.example.aftrevents.data.local.Evento
import com.example.aftrevents.R
import com.example.aftrevents.ui.theme.AftrEventsTheme

@Composable
fun EntradasScreen(onEventoClick: (Long) -> Unit) {
    val app = LocalContext.current.applicationContext as AftrApplication
    val vm: EntradasViewModel = viewModel(factory = EntradasViewModel.factory(app.repository))
    val eventos by vm.eventos.collectAsStateWithLifecycle()

    EntradasContent(eventos, onEventoClick)
}

@Composable
fun EntradasContent(eventos: List<Evento>, onEventoClick: (Long) -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (eventos.isEmpty()) {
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
                items(eventos, key = { it.id }) { evento ->
                    EntradaCard(evento, onClick = { onEventoClick(evento.id) })
                }
            }
        }
    }
}

// Tarjeta de una entrada (mockup 04, sin QR real: el código va en texto)
@Composable
private fun EntradaCard(evento: Evento, onClick: () -> Unit) {
    Card(
        onClick = onClick,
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
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.entrada_codigo, evento.id),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    // El número va dos veces: una elige la forma (singular/plural), otra se escribe
                    text = pluralStringResource(
                        R.plurals.entradas_compradas,
                        evento.entradasCompradas,
                        evento.entradasCompradas
                    ),
                    style = MaterialTheme.typography.bodyMedium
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
            eventos = listOf(
                Evento(
                    id = 7,
                    nombre = "Afterdark · Xmas Edition",
                    descripcion = "",
                    fecha = "2026-12-19",
                    horaInicio = "23:00",
                    horaFin = "06:00",
                    lugar = "Sala Apolo",
                    lineUp = "DJ Uno",
                    precioDesde = 15.0,
                    aforo = 300,
                    entradasCompradas = 2,
                    imagen = ""
                )
            ),
            onEventoClick = {}
        )
    }
}
