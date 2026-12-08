package com.example.aftrevents.ui.rrpp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aftrevents.AftrApplication
import com.example.aftrevents.R
import com.example.aftrevents.ui.theme.AftrEventsTheme

// Pantalla "con estado": conoce el ViewModel
@Composable
fun AccesoRrppScreen(alEntrar: (Long) -> Unit) {
    val app = LocalContext.current.applicationContext as AftrApplication
    val vm: AccesoRrppViewModel = viewModel(factory = AccesoRrppViewModel.factory(app.rrppRepository))
    val ui by vm.ui.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(ui.rrppId) { ui.rrppId?.let(alEntrar) }

    AccesoRrppContent(
        ui = ui,
        onEmailChange = vm::onEmailChange,
        onTelefonoChange = vm::onTelefonoChange,
        onAcceder = {
            focusManager.clearFocus()          // cierra el teclado
            vm.acceder()
        }
    )
}

// Pantalla "sin estado": solo pinta lo que recibe (por eso se puede previsualizar)
@Composable
fun AccesoRrppContent(
    ui: AccesoRrppUiState,
    onEmailChange: (String) -> Unit,
    onTelefonoChange: (String) -> Unit,
    onAcceder: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.acceso_rrpp_titulo),
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = stringResource(R.string.acceso_rrpp_texto),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = ui.email,
            onValueChange = onEmailChange,
            label = { Text(stringResource(R.string.campo_email)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = ui.telefono,
            onValueChange = onTelefonoChange,
            label = { Text(stringResource(R.string.campo_telefono)) },
            singleLine = true,
            isError = ui.error,
            supportingText = {
                if (ui.error) Text(stringResource(R.string.error_acceso_rrpp))
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Done
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = onAcceder,
            enabled = ui.email.isNotBlank() && ui.telefono.isNotBlank() && !ui.entrando,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(stringResource(R.string.accion_acceder))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AccesoRrppPreview() {
    AftrEventsTheme {
        AccesoRrppContent(
            ui = AccesoRrppUiState(email = "izel@aftr.app", telefono = "600 000 000", error = true),
            onEmailChange = {},
            onTelefonoChange = {},
            onAcceder = {}
        )
    }
}