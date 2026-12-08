package com.example.aftrevents.data.qr

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Genera el QR en local (sin red) con ZXing. Solo se codifica el [contenido] (el UUID). */
object QrLocal {
    suspend fun generar(contenido: String, tamano: Int = 300): Bitmap = withContext(Dispatchers.Default) {
        val hints = mapOf(
            EncodeHintType.MARGIN to 2,
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M
        )
        val matriz = QRCodeWriter().encode(contenido, BarcodeFormat.QR_CODE, tamano, tamano, hints)
        val pixeles = IntArray(tamano * tamano)
        for (y in 0 until tamano) {
            for (x in 0 until tamano) {
                pixeles[y * tamano + x] = if (matriz[x, y]) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(pixeles, tamano, tamano, Bitmap.Config.ARGB_8888)
    }
}
