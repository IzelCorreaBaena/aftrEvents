package com.example.aftrevents.ui.tramos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aftrevents.AftrApplication
import com.example.aftrevents.R
import com.example.aftrevents.data.local.Tramo
import java.util.Locale

@Composable
fun TramosScreen(eventoId: Long, onVolver: () -> Unit) {
    val app = LocalContext.current.applicationContext as AftrApplication
    val vm: TramosViewModel = viewModel(
        key = "tramos_$eventoId",
        factory = TramosViewModel.factory(app.tramoRepository, eventoId)
    )
    val tramos by vm.tramos.collectAsStateWithLifecycle()
    val form by vm.form.collectAsStateWithLifecycle()
    val mensaje by vm.mensaje.collectAsStateWithLifecycle()

    val snackbar = remember { SnackbarHostState() }
    val textoMensaje = when (val m = mensaje) {
        is MensajeTramos.ErrorGuardar -> stringResource(R.string.tramos_error_guardar)
        is MensajeTramos.NoBorrable -> stringResource(R.string.tramos_no_borrable, m.nombre)
        null -> null
    }
    LaunchedEffect(textoMensaje) {
        if (textoMensaje != null) {
            snackbar.showSnackbar(textoMensaje)
            vm.descartarMensaje()
        }
    }

    TramosContent(
        tramos = tramos,
        form = form,
        snackbar = snackbar,
        onVolver = onVolver,
        onNombre = vm::onNombre,
        onPrecio = vm::onPrecio,
        onCantidad = vm::onCantidad,
        onCrear = vm::crear,
        onBorrar = vm::borrar
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TramosContent(
    tramos: List<Tramo>?,
    form: TramoFormState,
    snackbar: SnackbarHostState,
    onVolver: () -> Unit,
    onNombre: (String) -> Unit,
    onPrecio: (String) -> Unit,
    onCantidad: (String) -> Unit,
    onCrear: () -> Unit,
    onBorrar: (Tramo) -> Unit
) {
    var porBorrar by remember { mutableStateOf<Tramo?>(null) }
    val ordenados = remember(tramos) { tramos?.sortedWith(compareBy({ it.orden }, { it.id })) }
    val activoId = ordenados?.firstOrNull { !it.agotado() }?.id

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tramos_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.cd_volver))
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        if (ordenados == null) {
            Column(
                Modifier.fillMaxSize().padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (ordenados.isEmpty()) {
                item { Text(stringResource(R.string.tramos_vacio), style = MaterialTheme.typography.bodyLarge) }
            }
            items(ordenados, key = { it.id }) { t ->
                TramoItem(t, activo = t.id == activoId, onBorrar = { porBorrar = t })
            }
            item {
                FormularioTramo(form, onNombre, onPrecio, onCantidad, onCrear)
            }
        }
    }

    porBorrar?.let { t ->
        AlertDialog(
            onDismissRequest = { porBorrar = null },
            title = { Text(stringResource(R.string.tramos_borrar_titulo)) },
            text = { Text(stringResource(R.string.tramos_borrar_mensaje, t.nombre)) },
            confirmButton = {
                TextButton(onClick = { onBorrar(t); porBorrar = null }) {
                    Text(stringResource(R.string.accion_borrar))
                }
            },
            dismissButton = {
                TextButton(onClick = { porBorrar = null }) {
                    Text(stringResource(R.string.accion_cancelar))
                }
            }
        )
    }
}

@Composable
private fun TramoItem(t: Tramo, activo: Boolean, onBorrar: () -> Unit) {
    val colores = if (activo) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else {
        CardDefaults.cardColors()
    }
    Card(Modifier.fillMaxWidth(), colors = colores) {
        Row(
            Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(t.nombre, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.tramos_precio, String.format(Locale.getDefault(), "%.2f", t.precio)),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    stringResource(R.string.tramos_vendidas, t.vendidas, t.cantidad),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (t.agotado() || activo) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (t.agotado()) {
                            SuggestionChip(onClick = {}, label = { Text(stringResource(R.string.tramos_agotado)) })
                        }
                        if (activo) {
                            SuggestionChip(onClick = {}, label = { Text(stringResource(R.string.tramos_activo)) })
                        }
                    }
                }
            }
            IconButton(onClick = onBorrar) {
                Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.tramos_cd_borrar))
            }
        }
    }
}

@Composable
private fun FormularioTramo(
    form: TramoFormState,
    onNombre: (String) -> Unit,
    onPrecio: (String) -> Unit,
    onCantidad: (String) -> Unit,
    onCrear: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.tramos_nuevo), style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = form.nombre,
            onValueChange = onNombre,
            label = { Text(stringResource(R.string.tramos_campo_nombre)) },
            isError = ErrorCampoTramo.NOMBRE in form.errores,
            supportingText = {
                if (ErrorCampoTramo.NOMBRE in form.errores) Text(stringResource(R.string.tramos_error_nombre))
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = form.precio,
            onValueChange = onPrecio,
            label = { Text(stringResource(R.string.tramos_campo_precio)) },
            isError = ErrorCampoTramo.PRECIO in form.errores,
            supportingText = {
                if (ErrorCampoTramo.PRECIO in form.errores) Text(stringResource(R.string.tramos_error_precio))
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = form.cantidad,
            onValueChange = onCantidad,
            label = { Text(stringResource(R.string.tramos_campo_cantidad)) },
            isError = ErrorCampoTramo.CANTIDAD in form.errores,
            supportingText = {
                if (ErrorCampoTramo.CANTIDAD in form.errores) Text(stringResource(R.string.tramos_error_cantidad))
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(onClick = onCrear, enabled = !form.guardando, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.accion_anadir))
        }
    }
}
