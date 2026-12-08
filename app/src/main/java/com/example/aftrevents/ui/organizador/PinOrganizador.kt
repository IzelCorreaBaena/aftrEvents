package com.example.aftrevents.ui.organizador

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.aftrevents.AftrApplication
import com.example.aftrevents.R
import com.example.aftrevents.data.seguridad.OrganizadorAuth
import com.example.aftrevents.data.seguridad.ResultadoPin
import com.example.aftrevents.domain.PIN_LONGITUD_MAX
import com.example.aftrevents.domain.esPinValido
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
private fun organizadorAuth(): OrganizadorAuth =
    (LocalContext.current.applicationContext as AftrApplication).organizadorAuth

/**
 * Envuelve una pantalla de gestión: si la sesión de organizador no está abierta,
 * muestra la petición de PIN (o su creación la primera vez) en lugar del contenido.
 * Una vez dentro, la pantalla no se cierra aunque caduque la sesión a mitad de edición.
 */
@Composable
fun ZonaOrganizador(onCancelar: () -> Unit, contenido: @Composable () -> Unit) {
    val auth = organizadorAuth()
    var concedido by rememberSaveable { mutableStateOf(auth.estaDesbloqueado()) }
    if (concedido) {
        contenido()
    } else {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                PinFormulario(
                    onCorrecto = { concedido = true },
                    onCancelar = onCancelar,
                    modifier = Modifier.widthIn(max = 420.dp)
                )
            }
        }
    }
}

/** Pide el PIN en un diálogo antes de una acción puntual (p. ej. borrar). */
@Composable
fun PinDialog(onCorrecto: () -> Unit, onCancelar: () -> Unit) {
    Dialog(onDismissRequest = onCancelar) {
        Card { PinFormulario(onCorrecto, onCancelar, Modifier.padding(20.dp)) }
    }
}

/** Ejecuta [accion] directamente si la sesión está abierta, o tras pedir el PIN. */
class PuertaOrganizador internal constructor(
    private val auth: OrganizadorAuth,
    private val pedir: (() -> Unit) -> Unit
) {
    fun ejecutar(accion: () -> Unit) {
        if (auth.estaDesbloqueado()) accion() else pedir(accion)
    }
}

@Composable
fun rememberPuertaOrganizador(): PuertaOrganizador {
    val auth = organizadorAuth()
    var pendiente by remember { mutableStateOf<(() -> Unit)?>(null) }
    pendiente?.let { accion ->
        PinDialog(
            onCorrecto = { pendiente = null; accion() },
            onCancelar = { pendiente = null }
        )
    }
    return remember(auth) { PuertaOrganizador(auth) { pendiente = it } }
}

@Composable
fun PinFormulario(onCorrecto: () -> Unit, onCancelar: () -> Unit, modifier: Modifier = Modifier) {
    val auth = organizadorAuth()
    val tienePin by auth.tienePin.collectAsStateWithLifecycle()
    val crear = !tienePin
    val scope = rememberCoroutineScope()

    var pin by rememberSaveable { mutableStateOf("") }
    var confirmar by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var procesando by remember { mutableStateOf(false) }
    var bloqueoMs by remember { mutableLongStateOf(auth.bloqueoRestanteMs()) }

    // Cuenta atrás del bloqueo
    LaunchedEffect(bloqueoMs > 0) {
        while (bloqueoMs > 0) {
            delay(1_000)
            bloqueoMs = auth.bloqueoRestanteMs()
        }
        error = null
    }

    val txtFormato = stringResource(R.string.organizador_error_formato)
    val txtNoCoinciden = stringResource(R.string.organizador_error_no_coinciden)
    val txtYaExiste = stringResource(R.string.organizador_error_ya_existe)
    val ctx = LocalContext.current

    fun enviar() {
        if (procesando || bloqueoMs > 0) return
        if (!esPinValido(pin)) { error = txtFormato; return }
        if (crear && pin != confirmar) { error = txtNoCoinciden; return }
        procesando = true
        scope.launch {
            val r = if (crear) auth.crearPin(pin) else auth.verificar(pin)
            procesando = false
            when (r) {
                ResultadoPin.Correcto -> { pin = ""; confirmar = ""; onCorrecto() }
                ResultadoPin.FormatoInvalido -> error = txtFormato
                ResultadoPin.YaExiste -> error = txtYaExiste
                ResultadoPin.SinPin -> error = null // tienePin pasará a false y se mostrará el modo crear
                is ResultadoPin.Incorrecto -> {
                    pin = ""
                    error = ctx.resources.getQuantityString(
                        R.plurals.organizador_error_incorrecto, r.intentosRestantes, r.intentosRestantes
                    )
                }
                is ResultadoPin.Bloqueado -> { pin = ""; bloqueoMs = r.restanteMs }
            }
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(if (crear) R.string.organizador_titulo_crear else R.string.organizador_titulo_verificar),
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            stringResource(if (crear) R.string.organizador_texto_crear else R.string.organizador_texto_verificar),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CampoPin(
            valor = pin,
            onCambio = { pin = it; error = null },
            etiqueta = stringResource(R.string.organizador_campo_pin),
            habilitado = !procesando && bloqueoMs == 0L,
            ultimo = !crear,
            onListo = ::enviar
        )
        if (crear) {
            CampoPin(
                valor = confirmar,
                onCambio = { confirmar = it; error = null },
                etiqueta = stringResource(R.string.organizador_campo_confirmar),
                habilitado = !procesando,
                ultimo = true,
                onListo = ::enviar
            )
        }
        val mensaje = if (bloqueoMs > 0)
            stringResource(R.string.organizador_error_bloqueado, ((bloqueoMs + 999) / 1000).toInt())
        else error
        if (mensaje != null) Text(mensaje, color = MaterialTheme.colorScheme.error)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onCancelar) { Text(stringResource(R.string.accion_cancelar)) }
            Button(
                onClick = ::enviar,
                enabled = !procesando && bloqueoMs == 0L,
                modifier = Modifier.height(48.dp)
            ) {
                if (procesando) CircularProgressIndicator(Modifier.height(20.dp), strokeWidth = 2.dp)
                else Text(stringResource(if (crear) R.string.organizador_crear else R.string.organizador_entrar))
            }
        }
    }
}

/** Diálogo para cambiar el PIN; exige el actual. */
@Composable
fun CambiarPinDialog(onCerrar: (cambiado: Boolean) -> Unit) {
    val auth = organizadorAuth()
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    var actual by rememberSaveable { mutableStateOf("") }
    var nuevo by rememberSaveable { mutableStateOf("") }
    var confirmar by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var procesando by remember { mutableStateOf(false) }

    fun enviar() {
        if (procesando) return
        if (!esPinValido(nuevo)) { error = ctx.getString(R.string.organizador_error_formato); return }
        if (nuevo != confirmar) { error = ctx.getString(R.string.organizador_error_no_coinciden); return }
        procesando = true
        scope.launch {
            val r = auth.cambiarPin(actual, nuevo)
            procesando = false
            error = when (r) {
                ResultadoPin.Correcto -> { onCerrar(true); null }
                is ResultadoPin.Incorrecto -> ctx.resources.getQuantityString(
                    R.plurals.organizador_error_incorrecto, r.intentosRestantes, r.intentosRestantes
                )
                is ResultadoPin.Bloqueado ->
                    ctx.getString(R.string.organizador_error_bloqueado, ((r.restanteMs + 999) / 1000).toInt())
                else -> ctx.getString(R.string.organizador_error_formato)
            }
            if (r != ResultadoPin.Correcto) actual = ""
        }
    }

    Dialog(onDismissRequest = { onCerrar(false) }) {
        Card {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.organizador_cambiar_pin), style = MaterialTheme.typography.titleLarge)
                CampoPin(actual, { actual = it; error = null }, stringResource(R.string.organizador_campo_actual), !procesando, false) {}
                CampoPin(nuevo, { nuevo = it; error = null }, stringResource(R.string.organizador_campo_nuevo), !procesando, false) {}
                CampoPin(confirmar, { confirmar = it; error = null }, stringResource(R.string.organizador_campo_confirmar), !procesando, true, ::enviar)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { onCerrar(false) }) { Text(stringResource(R.string.accion_cancelar)) }
                    Button(onClick = ::enviar, enabled = !procesando) { Text(stringResource(R.string.organizador_crear)) }
                }
            }
        }
    }
}

@Composable
private fun CampoPin(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    habilitado: Boolean,
    ultimo: Boolean,
    onListo: () -> Unit
) {
    OutlinedTextField(
        value = valor,
        onValueChange = { nuevo -> onCambio(nuevo.filter { it in '0'..'9' }.take(PIN_LONGITUD_MAX)) },
        label = { Text(etiqueta) },
        singleLine = true,
        enabled = habilitado,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = if (ultimo) ImeAction.Done else ImeAction.Next
        ),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onListo() }),
        modifier = Modifier.fillMaxWidth()
    )
}
