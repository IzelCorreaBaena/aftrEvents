package com.example.aftrevents.ui.components

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import com.example.aftrevents.data.qr.QrLocal

private const val QR_BASE = "https://api.qrserver.com/v1/create-qr-code/?size=300x300&margin=10&data="

/** URL de QR Server para [codigo]. Solo se envia el codigo (UUID), nunca datos personales. */
fun urlQr(codigo: String): String = QR_BASE + Uri.encode(codigo)

/** QR de [codigo]: carga de QR Server con Coil y, si falla (sin red), lo genera en local con ZXing. */
@Composable
fun QrImage(codigo: String, modifier: Modifier = Modifier, contentDescription: String? = null) {
    var fallo by remember(codigo) { mutableStateOf(false) }
    if (!fallo) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(urlQr(codigo))
                .diskCachePolicy(CachePolicy.DISABLED)   // el codigo de entrada no se guarda en disco
                .build(),
            contentDescription = contentDescription,
            modifier = modifier.background(Color.White),
            contentScale = ContentScale.Fit,
            onError = { fallo = true }
        )
    } else {
        val local by produceLocal(codigo)
        local?.let {
            Image(
                bitmap = it,
                contentDescription = contentDescription,
                modifier = modifier.background(Color.White),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
private fun produceLocal(codigo: String) = androidx.compose.runtime.produceState<ImageBitmap?>(null, codigo) {
    value = QrLocal.generar(codigo).asImageBitmap()
}
