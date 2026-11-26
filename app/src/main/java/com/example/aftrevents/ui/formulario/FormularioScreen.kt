package com.example.aftrevents.ui.formulario

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.Composable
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
    val vm: FormularioViewModel = viewModel(factory = FormularioViewModel.factory(app.repository, eventoId))
    val ui by vm.ui.collectAsStateWithLifecycle()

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

            Column(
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

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        error = if (ui.errorAforo) R.string.error_aforo else null,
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

                Button(
                    onClick = { vm.guardar(alTerminar = onTerminar) },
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
