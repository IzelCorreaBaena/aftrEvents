package com.example.aftrevents.ui.compra

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aftrevents.AftrApplication
import com.example.aftrevents.R
import com.example.aftrevents.data.local.Tramo
import com.example.aftrevents.domain.CampoAsistente
import com.example.aftrevents.domain.MAX_ENTRADAS_POR_COMPRA
import com.example.aftrevents.ui.theme.AftrEventsTheme

@Composable
fun CompraScreen(
    eventoId: Long,
    onVolver: () -> Unit,
    onCompraCompletada: () -> Unit
) {
    val app = LocalContext.current.applicationContext as AftrApplication
    val vm: CompraViewModel = viewModel(
        key = "compra_$eventoId",
        factory = CompraViewModel.factory(
            app.compraRepository, app.tramoRepository, app.repository, eventoId
        )
    )
    val estado by vm.estado.collectAsStateWithLifecycle()

    LaunchedEffect(estado.compraCompletada) {
        if (estado.compraCompletada) onCompraCompletada()
    }

    CompraContent(
        estado = estado,
        onVolver = onVolver,
        onCantidad = vm::cambiarCantidad,
        onEditar = vm::editar,
        onConfirmar = vm::confirmar
    )
}

@Composable
fun CompraContent(
    estado: CompraUiState,
    onVolver: () -> Unit,
    onCantidad: (Int) -> Unit,
    onEditar: (indice: Int, campo: CampoAsistente, valor: String) -> Unit,
    onConfirmar: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().imePadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onVolver) {
                    Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.cd_volver))
                }
                Text(
                    stringResource(R.string.compra_titulo),
                    style = MaterialTheme.typography.titleLarge
                )
            }

            when {
                estado.cargando -> Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                    Text(stringResource(R.string.cargando))
                }
                estado.tramo == null -> Box(
                    Modifier.weight(1f).fillMaxWidth().padding(20.dp), Alignment.Center
                ) {
                    Text(stringResource(R.string.compra_sin_tramo))
                }
                else -> CompraFormulario(
                    estado, onCantidad, onEditar, Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (estado.avisoTramoCambiado) {
                    Text(
                        text = stringResource(R.string.compra_aviso_tramo_cambiado),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                estado.error?.let {
                    Text(
                        text = textoError(it),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.compra_total, estado.total),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = onConfirmar, enabled = estado.puedeConfirmar) {
                        Text(
                            stringResource(
                                if (estado.procesando) R.string.compra_procesando
                                else R.string.compra_confirmar
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompraFormulario(
    estado: CompraUiState,
    onCantidad: (Int) -> Unit,
    onEditar: (Int, CampoAsistente, String) -> Unit,
    modifier: Modifier
) {
    val tramo = estado.tramo ?: return
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (estado.nombreEvento.isNotBlank()) {
            Text(estado.nombreEvento, style = MaterialTheme.typography.headlineSmall)
        }
        Text(
            stringResource(R.string.compra_tramo_info, tramo.nombre, tramo.precio, tramo.restantes()),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Stepper de cantidad: 1..10 y no más que las restantes del tramo
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.compra_cantidad), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.compra_cantidad_ayuda, MAX_ENTRADAS_POR_COMPRA),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val menos = stringResource(R.string.cd_cantidad_menos)
            val mas = stringResource(R.string.cd_cantidad_mas)
            OutlinedButton(
                onClick = { onCantidad(estado.cantidad - 1) },
                enabled = estado.cantidad > 1 && !estado.procesando,
                modifier = Modifier.semantics { contentDescription = menos }
            ) { Text("−") }
            Text(
                estado.cantidad.toString(),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            OutlinedButton(
                onClick = { onCantidad(estado.cantidad + 1) },
                enabled = estado.cantidad < estado.maximo && !estado.procesando,
                modifier = Modifier.semantics { contentDescription = mas }
            ) { Text("+") }
        }

        estado.asistentes.forEachIndexed { i, a ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.compra_entrada_n, i + 1),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    CampoTexto(
                        valor = a.nombre,
                        etiqueta = R.string.compra_campo_nombre,
                        error = estado.errorVisible(i, CampoAsistente.NOMBRE),
                        mensajeError = R.string.compra_error_nombre,
                        teclado = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        habilitado = !estado.procesando
                    ) { onEditar(i, CampoAsistente.NOMBRE, it) }
                    CampoTexto(
                        valor = a.apellidos,
                        etiqueta = R.string.compra_campo_apellidos,
                        error = estado.errorVisible(i, CampoAsistente.APELLIDOS),
                        mensajeError = R.string.compra_error_apellidos,
                        teclado = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        habilitado = !estado.procesando
                    ) { onEditar(i, CampoAsistente.APELLIDOS, it) }
                    CampoTexto(
                        valor = a.documento,
                        etiqueta = R.string.compra_campo_documento,
                        error = estado.errorVisible(i, CampoAsistente.DOCUMENTO),
                        mensajeError = if (i in estado.repetidos) R.string.compra_error_documento_repetido
                            else R.string.compra_error_documento,
                        teclado = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            keyboardType = KeyboardType.Ascii,
                            imeAction = ImeAction.Next
                        ),
                        habilitado = !estado.procesando
                    ) { onEditar(i, CampoAsistente.DOCUMENTO, it) }
                    CampoTexto(
                        valor = a.email,
                        etiqueta = R.string.compra_campo_email,
                        error = estado.errorVisible(i, CampoAsistente.EMAIL),
                        mensajeError = R.string.compra_error_email,
                        teclado = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = if (i == estado.asistentes.lastIndex) ImeAction.Done else ImeAction.Next
                        ),
                        habilitado = !estado.procesando
                    ) { onEditar(i, CampoAsistente.EMAIL, it) }
                }
            }
        }
        Spacer(Modifier.padding(4.dp))
    }
}

@Composable
private fun CampoTexto(
    valor: String,
    etiqueta: Int,
    error: Boolean,
    mensajeError: Int,
    teclado: KeyboardOptions,
    habilitado: Boolean,
    alCambiar: (String) -> Unit
) {
    OutlinedTextField(
        value = valor,
        onValueChange = alCambiar,
        label = { Text(stringResource(etiqueta)) },
        isError = error,
        supportingText = if (error) {
            { Text(stringResource(mensajeError)) }
        } else null,
        singleLine = true,
        enabled = habilitado,
        keyboardOptions = teclado,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun textoError(e: ErrorCompra): String = when (e) {
    ErrorCompra.Cantidad -> stringResource(R.string.compra_error_cantidad, MAX_ENTRADAS_POR_COMPRA)
    is ErrorCompra.SinStock -> stringResource(R.string.compra_error_sin_stock, e.restantes)
    ErrorCompra.TramoAgotado -> stringResource(R.string.compra_error_tramo_agotado)
    ErrorCompra.Datos -> stringResource(R.string.compra_error_datos)
    ErrorCompra.EventoInexistente -> stringResource(R.string.compra_error_evento)
    ErrorCompra.Desconocido -> stringResource(R.string.compra_error_desconocido)
}

@Preview
@Composable
private fun CompraPreview() {
    AftrEventsTheme {
        CompraContent(
            estado = CompraUiState(
                cargando = false,
                nombreEvento = "Neon Nights",
                tramo = Tramo(id = 1, eventoId = 1, nombre = "Early bird", precio = 30.0, cantidad = 200, vendidas = 5),
                cantidad = 2,
                asistentes = listOf(AsistenteForm(), AsistenteForm())
            ),
            onVolver = {}, onCantidad = {}, onEditar = { _, _, _ -> }, onConfirmar = {}
        )
    }
}
