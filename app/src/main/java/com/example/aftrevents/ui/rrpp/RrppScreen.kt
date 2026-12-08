package com.example.aftrevents.ui.rrpp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aftrevents.AftrApplication
import com.example.aftrevents.R
import com.example.aftrevents.data.local.Evento
import com.example.aftrevents.ui.theme.AftrEventsTheme
import com.example.aftrevents.ui.organizador.CambiarPinDialog
import android.widget.Toast
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

// Pestaña RRPP: acceso para RRPP y gestión por evento para el organizador
@Composable
fun RrppScreen(
    onAcceso: () -> Unit,
    onGestionarEvento: (Long) -> Unit
) {
    val app = LocalContext.current.applicationContext as AftrApplication
    val vm: RrppViewModel = viewModel(factory = RrppViewModel.factory(app.repository))
    val eventos by vm.eventos.collectAsStateWithLifecycle()

    // Sesión de organizador: permite cerrarla o cambiar el PIN desde aquí
    val auth = app.organizadorAuth
    val tienePin by auth.tienePin.collectAsStateWithLifecycle()
    val desbloqueadoHasta by auth.desbloqueadoHasta.collectAsStateWithLifecycle()
    val sesionAbierta = desbloqueadoHasta > System.currentTimeMillis()
    var cambiandoPin by rememberSaveable { mutableStateOf(false) }
    val contexto = LocalContext.current

    RrppContent(
        eventos = eventos,
        onAcceso = onAcceso,
        onGestionarEvento = onGestionarEvento,
        tienePin = tienePin,
        sesionAbierta = sesionAbierta,
        onBloquear = { auth.bloquear() },
        onCambiarPin = { cambiandoPin = true }
    )
    if (cambiandoPin) {
        CambiarPinDialog { cambiado ->
            cambiandoPin = false
            if (cambiado) {
                Toast.makeText(contexto, R.string.organizador_pin_cambiado, Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
fun RrppContent(
    eventos: List<Evento>,
    onAcceso: () -> Unit,
    onGestionarEvento: (Long) -> Unit,
    tienePin: Boolean = false,
    sesionAbierta: Boolean = false,
    onBloquear: () -> Unit = {},
    onCambiarPin: () -> Unit = {}
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.rrpp_titulo),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = stringResource(R.string.rrpp_tab_intro),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onAcceso,
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) { Text(stringResource(R.string.rrpp_tab_acceso)) }
                    if (tienePin) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (sesionAbierta) {
                                Text(
                                    stringResource(R.string.organizador_desbloqueado),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onBloquear) {
                                    Text(stringResource(R.string.organizador_bloquear))
                                }
                            }
                            TextButton(onClick = onCambiarPin) {
                                Text(stringResource(R.string.organizador_cambiar_pin))
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.rrpp_tab_eventos),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
            if (eventos.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.rrpp_tab_sin_eventos),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(eventos, key = { it.id }) { e ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(e.nombre, style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.evento_fecha_lugar, e.fecha, e.lugar),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        OutlinedButton(onClick = { onGestionarEvento(e.id) }) {
                            Text(stringResource(R.string.rrpp_tab_gestionar))
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RrppPreview() {
    AftrEventsTheme {
        RrppContent(
            eventos = listOf(
                Evento(
                    id = 1, nombre = "Noche AFTR", descripcion = "", fecha = "2026-12-20",
                    horaInicio = "23:00", horaFin = "06:00", lugar = "Sala Apolo", lineUp = "",
                    precioDesde = 15.0, aforo = 300, entradasCompradas = 0, imagen = ""
                )
            ),
            onAcceso = {},
            onGestionarEvento = {}
        )
    }
}
