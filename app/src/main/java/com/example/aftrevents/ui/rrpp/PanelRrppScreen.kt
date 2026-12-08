package com.example.aftrevents.ui.rrpp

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aftrevents.AftrApplication
import com.example.aftrevents.R
import com.example.aftrevents.data.local.Evento
import com.example.aftrevents.data.local.Rrpp
import com.example.aftrevents.ui.theme.AftrEventsTheme

// Panel del RRPP. Callbacks: onEscanear(eventoId, rrppId) y onGestionarTramos(eventoId).
@Composable
fun PanelRrppScreen(
    rrppId: Long,
    onEscanear: (eventoId: Long, rrppId: Long) -> Unit,
    onGestionarTramos: (eventoId: Long) -> Unit,
    onVolver: () -> Unit
) {
    val app = LocalContext.current.applicationContext as AftrApplication
    val vm: PanelRrppViewModel = viewModel(
        key = "panel_rrpp_$rrppId",
        factory = PanelRrppViewModel.factory(
            app.rrppRepository, app.repository, app.entradaRepository, rrppId
        )
    )
    val ui by vm.ui.collectAsStateWithLifecycle()

    PanelRrppContent(
        ui = ui,
        onVolver = onVolver,
        onEscanear = { d -> onEscanear(d.rrpp.eventoId, d.rrpp.id) },
        onGestionarTramos = { d -> onGestionarTramos(d.rrpp.eventoId) }
    )
}

@Composable
fun PanelRrppContent(
    ui: PanelRrppUiState,
    onVolver: () -> Unit,
    onEscanear: (PanelRrppUiState.Datos) -> Unit,
    onGestionarTramos: (PanelRrppUiState.Datos) -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                IconButton(onClick = onVolver) {
                    Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.cd_volver))
                }
            }
            when (ui) {
                PanelRrppUiState.Cargando ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                PanelRrppUiState.RrppNoExiste ->
                    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                        Text(
                            stringResource(R.string.panel_no_existe),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                is PanelRrppUiState.Datos -> PanelDatos(ui, onEscanear, onGestionarTramos)
            }
        }
    }
}

@Composable
private fun PanelDatos(
    d: PanelRrppUiState.Datos,
    onEscanear: (PanelRrppUiState.Datos) -> Unit,
    onGestionarTramos: (PanelRrppUiState.Datos) -> Unit
) {
    val r = d.rrpp
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(R.string.panel_rrpp_titulo, r.nombre),
            style = MaterialTheme.typography.headlineSmall
        )

        if (!r.activo) {
            Text(stringResource(R.string.panel_inactivo), color = MaterialTheme.colorScheme.error)
        }
        if (d.evento == null) {
            Text(stringResource(R.string.panel_evento_no_existe), color = MaterialTheme.colorScheme.error)
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Dato(R.string.panel_evento, d.evento?.nombre ?: "-")
                Dato(R.string.panel_codigo, r.codigo())
                Dato(R.string.panel_enlace, r.enlace())
                Dato(
                    R.string.panel_estado,
                    stringResource(
                        if (r.activo) R.string.panel_estado_activo else R.string.panel_estado_inactivo
                    )
                )
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Dato(R.string.panel_vendidas, r.entradasVendidas.toString())
                Dato(R.string.panel_comision, stringResource(R.string.precio_euros, r.comisionGenerada()))
                Dato(
                    R.string.panel_validadas,
                    stringResource(R.string.panel_validadas_valor, d.validadas, d.totalEntradas)
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        Button(
            onClick = { onEscanear(d) },
            enabled = d.puedeEscanear,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text(stringResource(R.string.panel_escanear)) }

        OutlinedButton(
            onClick = { onGestionarTramos(d) },
            enabled = d.evento != null,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text(stringResource(R.string.panel_tramos)) }
    }
}

@Composable
private fun Dato(etiqueta: Int, valor: String) {
    Column {
        Text(
            stringResource(etiqueta),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(valor, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(showBackground = true)
@Composable
private fun PanelRrppPreview() {
    AftrEventsTheme {
        PanelRrppContent(
            ui = PanelRrppUiState.Datos(
                rrpp = Rrpp(
                    id = 1, eventoId = 1, nombre = "Izel", apellido = "Cruz",
                    email = "i@aftr.app", telefono = "600", comision = 1.5, entradasVendidas = 12
                ),
                evento = Evento(
                    id = 1, nombre = "Noche AFTR", descripcion = "", fecha = "2026-12-20",
                    horaInicio = "23:00", horaFin = "06:00", lugar = "Sala Apolo", lineUp = "",
                    precioDesde = 15.0, aforo = 300, entradasCompradas = 12, imagen = ""
                ),
                validadas = 5, totalEntradas = 12
            ),
            onVolver = {}, onEscanear = {}, onGestionarTramos = {}
        )
    }
}
