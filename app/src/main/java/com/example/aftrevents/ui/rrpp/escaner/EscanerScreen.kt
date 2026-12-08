package com.example.aftrevents.ui.rrpp.escaner

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aftrevents.AftrApplication
import com.example.aftrevents.R
import com.example.aftrevents.domain.ResultadoValidacion
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EscanerScreen(eventoId: Long, rrppId: Long, onVolver: () -> Unit) {
    val app = LocalContext.current.applicationContext as AftrApplication
    val vm: EscanerViewModel = viewModel(
        key = "escaner-$eventoId-$rrppId",
        factory = EscanerViewModel.factory(
            app.entradaRepository, app.database.tramoDao(), eventoId, rrppId
        )
    )
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var permiso by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var pedido by remember { mutableStateOf(false) }

    // El permiso puede cambiar desde Ajustes: se vuelve a comprobar al reanudar la pantalla
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) {
                permiso = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permiso = it
        pedido = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.escaner_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.cd_volver))
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Box(Modifier.fillMaxWidth().weight(1f)) {
                if (permiso) {
                    CamaraPreview(
                        activo = ui.escaneando,
                        onCodigo = vm::onCodigoDetectado
                    )
                    if (ui.procesando) {
                        CircularProgressIndicator(Modifier.align(Alignment.Center))
                    }
                    ui.resultado?.let {
                        ResultadoPanel(it, vm::siguiente, Modifier.fillMaxSize())
                    }
                } else {
                    PermisoPanel(
                        denegado = pedido,
                        onConceder = { launcher.launch(Manifest.permission.CAMERA) },
                        onAjustes = { abrirAjustes(context) }
                    )
                }
                // En modo manual sin cámara el resultado también debe verse
                if (!permiso) {
                    ui.resultado?.let {
                        ResultadoPanel(it, vm::siguiente, Modifier.fillMaxSize())
                    }
                }
            }
            if (ui.resultado == null) {
                EntradaManual(
                    codigo = ui.codigoManual,
                    habilitado = !ui.procesando,
                    error = ui.error,
                    onCambio = vm::onCodigoManualChange,
                    onValidar = vm::validarManual
                )
            }
        }
    }
}

@Composable
private fun CamaraPreview(activo: Boolean, onCodigo: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activoActual = rememberUpdatedState(activo)
    val onCodigoActual = rememberUpdatedState(onCodigo)
    var fallo by remember { mutableStateOf(false) }

    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }

    DisposableEffect(lifecycleOwner) {
        // Executor y analyzer nacen y mueren con el efecto (no sobreviven a un dispose)
        val executor = Executors.newSingleThreadExecutor()
        val analyzer = QrAnalyzer(activo = { activoActual.value }, onCodigo = { onCodigoActual.value(it) })
        val futuro = ProcessCameraProvider.getInstance(context)
        var proveedor: ProcessCameraProvider? = null
        var liberado = false
        futuro.addListener({
            if (liberado) return@addListener
            try {
                val p = futuro.get()
                proveedor = p
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val analisis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { it.setAnalyzer(executor, analyzer) }
                p.unbindAll()
                p.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analisis)
            } catch (e: Exception) {
                fallo = true
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            liberado = true
            proveedor?.unbindAll()
            analyzer.close()
            executor.shutdown()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        Text(
            text = stringResource(if (fallo) R.string.escaner_camara_error else R.string.escaner_apuntar),
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.5f))
                .padding(12.dp)
        )
    }
}

@Composable
private fun PermisoPanel(
    denegado: Boolean,
    onConceder: () -> Unit,
    onAjustes: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.escaner_permiso_titulo), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(
                if (denegado) R.string.escaner_permiso_denegado else R.string.escaner_permiso_explicacion
            ),
            textAlign = TextAlign.Center
        )
        Button(onClick = onConceder) { Text(stringResource(R.string.escaner_conceder)) }
        if (denegado) {
            OutlinedButton(onClick = onAjustes) { Text(stringResource(R.string.escaner_ajustes)) }
        }
    }
}

@Composable
private fun ResultadoPanel(resultado: ResultadoValidacion, onSiguiente: () -> Unit, modifier: Modifier) {
    val formato = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
    val (color, titulo, detalle) = when (resultado) {
        is ResultadoValidacion.Valida -> {
            val nombre = "${resultado.entrada.nombre} ${resultado.entrada.apellidos}".trim()
            Triple(
                Color(0xFF2E7D32),
                stringResource(R.string.escaner_valida),
                if (resultado.tramoNombre.isBlank()) {
                    stringResource(R.string.escaner_valida_sin_tramo, nombre)
                } else {
                    stringResource(R.string.escaner_valida_detalle, nombre, resultado.tramoNombre)
                }
            )
        }
        is ResultadoValidacion.YaUsada -> Triple(
            Color(0xFFC62828),
            stringResource(R.string.escaner_usada),
            stringResource(R.string.escaner_usada_detalle, formato.format(Date(resultado.fechaValidacion)))
        )
        ResultadoValidacion.NoExiste -> Triple(
            Color(0xFFC62828),
            stringResource(R.string.escaner_no_existe),
            stringResource(R.string.escaner_no_existe_detalle)
        )
        ResultadoValidacion.OtroEvento -> Triple(
            Color(0xFFEF6C00),
            stringResource(R.string.escaner_otro_evento),
            stringResource(R.string.escaner_otro_evento_detalle)
        )
        ResultadoValidacion.NoAutorizado -> Triple(
            Color(0xFF6A1B9A),
            stringResource(R.string.escaner_no_autorizado),
            stringResource(R.string.escaner_no_autorizado_detalle)
        )
    }
    Column(
        modifier = modifier.background(color).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(titulo, style = MaterialTheme.typography.headlineLarge, color = Color.White, textAlign = TextAlign.Center)
        Text(detalle, style = MaterialTheme.typography.titleMedium, color = Color.White, textAlign = TextAlign.Center)
        Button(
            onClick = onSiguiente,
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = color
            )
        ) { Text(stringResource(R.string.escaner_siguiente)) }
    }
}

@Composable
private fun EntradaManual(
    codigo: String,
    habilitado: Boolean,
    error: Boolean,
    onCambio: (String) -> Unit,
    onValidar: () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.escaner_manual_titulo), style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = codigo,
            onValueChange = onCambio,
            label = { Text(stringResource(R.string.escaner_manual_etiqueta)) },
            singleLine = true,
            isError = error,
            supportingText = if (error) {
                { Text(stringResource(R.string.escaner_error)) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onValidar() }),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = onValidar,
            enabled = habilitado && codigo.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { Text(stringResource(R.string.escaner_manual_validar)) }
    }
}

private fun abrirAjustes(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}
