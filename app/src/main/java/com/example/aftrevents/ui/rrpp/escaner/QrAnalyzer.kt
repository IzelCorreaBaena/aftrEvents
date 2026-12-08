package com.example.aftrevents.ui.rrpp.escaner

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

/**
 * Analizador de CameraX que lee códigos QR con ML Kit.
 * Mientras [activo] devuelva false los fotogramas se descartan (análisis pausado).
 */
class QrAnalyzer(
    private val activo: () -> Boolean,
    private val onCodigo: (String) -> Unit
) : ImageAnalysis.Analyzer, AutoCloseable {

    private val scanner: BarcodeScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
    )

    @Volatile
    private var cerrado = false

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val media = imageProxy.image
        if (cerrado || !activo() || media == null) {
            imageProxy.close()
            return
        }
        try {
            val imagen = InputImage.fromMediaImage(media, imageProxy.imageInfo.rotationDegrees)
            scanner.process(imagen)
                .addOnSuccessListener { codigos ->
                    val valor = codigos.firstNotNullOfOrNull { it.rawValue?.takeIf(String::isNotBlank) }
                    if (valor != null && !cerrado && activo()) onCodigo(valor)
                }
                .addOnCompleteListener { imageProxy.close() }
        } catch (e: Exception) {
            // Fallo síncrono (scanner cerrado, imagen inválida...): sin esto el frame no se libera
            imageProxy.close()
        }
    }

    override fun close() {
        cerrado = true
        scanner.close()
    }
}
