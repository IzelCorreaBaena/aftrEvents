package com.example.aftrevents.ui.formulario

import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.example.aftrevents.ui.components.CartelImagen
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aftrevents.AftrApplication

import com.example.aftrevents.R
import com.example.aftrevents.ui.components.FilaCheckbox

// eventoId == null -> crear; con número -> editar
@Composable
fun FormularioScreen(
    eventoId: Long?,
    onTerminar: () -> Unit
) {
    val app = LocalContext.current.applicationContext as AftrApplication
    val vm: FormularioViewModel = viewModel(factory = FormularioViewModel.factory(app.repository, app.tramoRepository, app.imagenStorage, eventoId))
    val ui by vm.ui.collectAsStateWithLifecycle()

    LaunchedEffect(ui.guardado) { if (ui.guardado) onTerminar() }

    val titulo = if (eventoId == null) R.string.formulario_nuevo else R.string.formulario_editar

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().imePadding()) {
            // Cabecera: volver + título
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onTerminar) {
                    Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.cd_volver))
                }
                Text(stringResource(titulo), style = MaterialTheme.typography.titleLarge)
            }

            if (ui.cargando) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Campo(
                    valor = ui.nombre,
                    onCambio = vm::onNombreChange,
                    etiqueta = R.string.campo_nombre,
                    error = if (ui.errorNombre) R.string.error_nombre else null
                )
                OutlinedTextField(
                    value = ui.descripcion,
                    onValueChange = vm::onDescripcionChange,
                    label = { Text(stringResource(R.string.campo_descripcion)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                // Cartel: Photo Picker (sin permisos de almacenamiento)
                val selector = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) {
                    vm.onCartelElegido(it)
                }
                val tieneCartel = ui.imagenNueva != null || ui.imagen.isNotBlank()
                Text(stringResource(R.string.cartel_titulo), style = MaterialTheme.typography.titleMedium)
                val formaCartel = Modifier.size(120.dp).clip(RoundedCornerShape(12.dp))
                if (ui.imagenNueva != null) {
                    AsyncImage(
                        model = ui.imagenNueva,
                        contentDescription = ui.nombre,
                        modifier = formaCartel,
                        contentScale = ContentScale.Crop
                    )
                } else {
                    CartelImagen(ui.imagen, ui.nombre, formaCartel)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = {
                        selector.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Text(stringResource(if (tieneCartel) R.string.cartel_cambiar else R.string.cartel_elegir))
                    }
                    if (tieneCartel) {
                        OutlinedButton(onClick = vm::onQuitarCartel) {
                            Text(stringResource(R.string.cartel_quitar))
                        }
                    }
                }
                if (ui.errorImagen) {
                    Text(
                        stringResource(R.string.cartel_error_guardar),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Campo(ui.fecha, vm::onFechaChange, R.string.campo_fecha)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Campo(ui.horaInicio, vm::onHoraInicioChange, R.string.campo_hora_inicio, Modifier.weight(1f))
                    Campo(ui.horaFin, vm::onHoraFinChange, R.string.campo_hora_fin, Modifier.weight(1f))
                }
                Campo(ui.lugar, vm::onLugarChange, R.string.campo_lugar)

                // Line-up: varias líneas, un artista por línea
                OutlinedTextField(
                    value = ui.lineUp,
                    onValueChange = vm::onLineUpChange,
                    label = { Text(stringResource(R.string.campo_line_up)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                // Con tramos, precio y aforo se gestionan en Tramos
                if (!ui.tieneTramos) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Campo(
                        valor = ui.precio,
                        onCambio = vm::onPrecioChange,
                        etiqueta = R.string.campo_precio,
                        error = if (ui.errorPrecio) R.string.error_precio else null,
                        teclado = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                    Campo(
                        valor = ui.aforo,
                        onCambio = vm::onAforoChange,
                        etiqueta = R.string.campo_aforo,
                        error = when {
                            ui.errorAforo -> R.string.error_aforo
                            ui.errorAforoBajo -> R.string.error_aforo_vendidas
                            else -> null
                        },
                        teclado = KeyboardType.Number,
                        modifier = Modifier.weight(1f)
                    )
                }

                FilaCheckbox(
                    texto = stringResource(R.string.check_mayores_18),
                    marcado = ui.soloMayores18,
                    onCambio = vm::onMayores18Change
                )
                FilaCheckbox(
                    texto = stringResource(R.string.check_destacado),
                    marcado = ui.destacado,
                    onCambio = vm::onDestacadoChange
                )

                if (ui.errorTramo) {
                    Text(
                        stringResource(R.string.error_tramo_defecto),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Button(
                    onClick = { vm.guardar() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.accion_guardar))
                }
            }
        }
    }
}

// Un OutlinedTextField de una línea con etiqueta y, si hace falta, mensaje de error
@Composable
private fun Campo(
    valor: String,
    onCambio: (String) -> Unit,
    @StringRes etiqueta: Int,
    modifier: Modifier = Modifier,
    @StringRes error: Int? = null,
    teclado: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(stringResource(etiqueta)) },
        isError = error != null,
        supportingText = error?.let { { Text(stringResource(it)) } },
        keyboardOptions = KeyboardOptions(keyboardType = teclado, imeAction = ImeAction.Next),
        singleLine = true,
        modifier = modifier.fillMaxWidth()
    )
}
