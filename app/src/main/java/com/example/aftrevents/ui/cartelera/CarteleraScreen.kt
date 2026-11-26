package com.example.aftrevents.ui.cartelera

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aftrevents.AftrApplication
import com.example.aftrevents.data.local.Evento
import com.example.aftrevents.R
import com.example.aftrevents.ui.components.EventoCard
import com.example.aftrevents.ui.theme.AftrEventsTheme


@Composable
fun CarteleraScreen(
    onEventoClick: (Long) -> Unit,
    onCrearEvento: () -> Unit
) {
    val app = LocalContext.current.applicationContext as AftrApplication
    val vm: CarteleraViewModel = viewModel(factory = CarteleraViewModel.factory(app.repository))
    val eventos by vm.eventos.collectAsStateWithLifecycle()

    CarteleraContent(eventos, onEventoClick, onCrearEvento)
}


@Composable
fun CarteleraContent(
    eventos: List<Evento>,
    onEventoClick: (Long) -> Unit,
    onCrearEvento: () -> Unit
) {
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCrearEvento,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.cd_crear_evento)
                )
            }
        }
    ) { padding ->
        if (eventos.isEmpty()) {
            Box(
                Modifier.fillMaxSize().padding(padding).padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.cartelera_vacia),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { CabeceraCartelera() }
                items(eventos, key = { it.id }) { evento ->
                    EventoCard(evento, onClick = { onEventoClick(evento.id) })
                }
            }
        }
    }
}

@Composable
private fun CabeceraCartelera() {
    Column(modifier = Modifier.padding(bottom = 8.dp)) {
        Text(
            text = stringResource(R.string.cartelera_marca),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(R.string.cartelera_titulo),
            style = MaterialTheme.typography.headlineSmall
        )
    }
}

@Preview
@Composable
private fun CarteleraPreview() {
    AftrEventsTheme {
        CarteleraContent(
            eventos = listOf(
                Evento(
                    id = 1,
                    nombre = "Afterdark · Xmas Edition",
                    descripcion = "",
                    fecha = "2026-12-19",
                    horaInicio = "23:00",
                    horaFin = "06:00",
                    lugar = "Sala Apolo",
                    lineUp = "DJ Uno\nDJ Dos",
                    precioDesde = 15.0,
                    aforo = 300,
                    entradasCompradas = 0,
                    imagen = ""
                )
            ),
            onEventoClick = {},
            onCrearEvento = {}
        )
    }
}

@Preview
@Composable
private fun CarteleraVaciaPreview() {
    AftrEventsTheme {
        CarteleraContent(eventos = emptyList(), onEventoClick = {}, onCrearEvento = {})
    }
}
