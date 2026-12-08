package com.example.aftrevents.ui.rrpp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aftrevents.AftrApplication
import com.example.aftrevents.R
import com.example.aftrevents.data.local.Rrpp
import com.example.aftrevents.ui.theme.AftrEventsTheme

// Gestión de RRPP de un evento (organizador).
// onGestionarTramos es opcional: si T9 lo pasa, aparece el botón de tramos.
@Composable
fun RrppEventoScreen(
    eventoId: Long,
    onVolver: () -> Unit,
    onGestionarTramos: ((Long) -> Unit)? = null
) {
    val app = LocalContext.current.applicationContext as AftrApplication
    val vm: RrppEventoViewModel =
        viewModel(factory = RrppEventoViewModel.factory(app.rrppRepository, eventoId))
    val lista by vm.rrpp.collectAsStateWithLifecycle()
    val alta by vm.alta.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    RrppEventoContent(
        rrpp = lista,
        alta = alta,
        onVolver = onVolver,
        onGestionarTramos = onGestionarTramos?.let { f -> { f(eventoId) } },
        onNombreChange = vm::onNombreChange,
        onApellidoChange = vm::onApellidoChange,
        onEmailChange = vm::onEmailChange,
        onTelefonoChange = vm::onTelefonoChange,
        onComisionChange = vm::onComisionChange,
        onAnadir = {
            focusManager.clearFocus()
            vm.anadir()
        },
        onCambiarActivo = vm::cambiarActivo,
        onEliminar = vm::eliminar
    )
}

@Composable
fun RrppEventoContent(
    rrpp: List<Rrpp>,
    alta: AltaRrppUiState,
    onVolver: () -> Unit,
    onGestionarTramos: (() -> Unit)?,
    onNombreChange: (String) -> Unit,
    onApellidoChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onTelefonoChange: (String) -> Unit,
    onComisionChange: (String) -> Unit,
    onAnadir: () -> Unit,
    onCambiarActivo: (Rrpp) -> Unit,
    onEliminar: (Rrpp) -> Unit
) {
    var aEliminar by remember { mutableStateOf<Rrpp?>(null) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onVolver) {
                    Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.cd_volver))
                }
                Text(
                    text = stringResource(R.string.rrpp_evento_titulo),
                    style = MaterialTheme.typography.titleLarge
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (onGestionarTramos != null) {
                    item {
                        OutlinedButton(onClick = onGestionarTramos, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.rrpp_evento_tramos))
                        }
                    }
                }
                item {
                    FormularioAlta(
                        alta, onNombreChange, onApellidoChange, onEmailChange,
                        onTelefonoChange, onComisionChange, onAnadir
                    )
                }
                if (rrpp.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.rrpp_vacio),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(rrpp, key = { it.id }) { r ->
                    FilaRrpp(r, onCambiarActivo = { onCambiarActivo(r) }, onEliminar = { aEliminar = r })
                }
            }
        }
    }

    aEliminar?.let { r ->
        AlertDialog(
            onDismissRequest = { aEliminar = null },
            title = { Text(stringResource(R.string.rrpp_eliminar_titulo, "${r.nombre} ${r.apellido}")) },
            text = { Text(stringResource(R.string.rrpp_eliminar_texto)) },
            confirmButton = {
                TextButton(onClick = { onEliminar(r); aEliminar = null }) {
                    Text(stringResource(R.string.accion_eliminar), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { aEliminar = null }) { Text(stringResource(R.string.accion_cancelar)) }
            }
        )
    }
}

@Composable
private fun FormularioAlta(
    alta: AltaRrppUiState,
    onNombreChange: (String) -> Unit,
    onApellidoChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onTelefonoChange: (String) -> Unit,
    onComisionChange: (String) -> Unit,
    onAnadir: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.rrpp_alta_titulo), style = MaterialTheme.typography.titleMedium)

        OutlinedTextField(
            value = alta.nombre, onValueChange = onNombreChange,
            label = { Text(stringResource(R.string.campo_nombre_rrpp)) },
            singleLine = true, isError = alta.errorCampos && alta.nombre.isBlank(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = alta.apellido, onValueChange = onApellidoChange,
            label = { Text(stringResource(R.string.campo_apellido)) },
            singleLine = true, isError = alta.errorCampos && alta.apellido.isBlank(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = alta.email, onValueChange = onEmailChange,
            label = { Text(stringResource(R.string.campo_email)) },
            singleLine = true,
            isError = alta.errorEmail || alta.errorEmailDuplicado || (alta.errorCampos && alta.email.isBlank()),
            supportingText = {
                when {
                    alta.errorEmailDuplicado -> Text(stringResource(R.string.error_email_duplicado))
                    alta.errorEmail -> Text(stringResource(R.string.error_email))
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = alta.telefono, onValueChange = onTelefonoChange,
            label = { Text(stringResource(R.string.campo_telefono)) },
            singleLine = true, isError = alta.errorTelefono || (alta.errorCampos && alta.telefono.isBlank()),
            supportingText = { if (alta.errorTelefono) Text(stringResource(R.string.error_telefono)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = alta.comision, onValueChange = onComisionChange,
            label = { Text(stringResource(R.string.campo_comision)) },
            singleLine = true,
            isError = alta.errorComision || (alta.errorCampos && alta.comision.isBlank()),
            supportingText = { if (alta.errorComision) Text(stringResource(R.string.error_comision)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth()
        )
        if (alta.errorCampos) {
            Text(
                stringResource(R.string.error_campos_rrpp),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Button(onClick = onAnadir, enabled = !alta.guardando, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text(stringResource(R.string.accion_anadir))
        }
    }
}

@Composable
private fun FilaRrpp(r: Rrpp, onCambiarActivo: () -> Unit, onEliminar: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(r.iniciales(), style = MaterialTheme.typography.titleMedium)
            }
            Column(Modifier.weight(1f)) {
                Text("${r.nombre} ${r.apellido}", style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.rrpp_codigo_enlace, r.codigo(), r.enlace()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    stringResource(R.string.rrpp_ventas, r.entradasVendidas, r.comisionGenerada()),
                    style = MaterialTheme.typography.bodySmall
                )
                if (!r.activo) {
                    Text(
                        stringResource(R.string.rrpp_inactivo_etiqueta),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Switch(checked = r.activo, onCheckedChange = { onCambiarActivo() })
                IconButton(onClick = onEliminar) {
                    Icon(
                        painterResource(R.drawable.ic_delete),
                        stringResource(R.string.cd_eliminar_rrpp),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RrppEventoPreview() {
    AftrEventsTheme {
        RrppEventoContent(
            rrpp = listOf(
                Rrpp(
                    id = 1, eventoId = 1, nombre = "Izel", apellido = "Cruz", email = "i@aftr.app",
                    telefono = "600000000", comision = 1.5, entradasVendidas = 12
                )
            ),
            alta = AltaRrppUiState(),
            onVolver = {}, onGestionarTramos = {},
            onNombreChange = {}, onApellidoChange = {}, onEmailChange = {},
            onTelefonoChange = {}, onComisionChange = {}, onAnadir = {},
            onCambiarActivo = {}, onEliminar = {}
        )
    }
}
