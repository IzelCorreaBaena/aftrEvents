package com.example.aftrevents.data.storage

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

class ImagenStorage(private val context: Context) {

    private val directorio: File get() = File(context.filesDir, "carteles")

    /**
     * Copia la imagen a filesDir/carteles/<uuid>.jpg y devuelve la ruta absoluta.
     * Lanza IOException si no es una imagen o supera [MAX_BYTES].
     */
    suspend fun copiarCartel(uri: Uri): String = withContext(Dispatchers.IO) {
        val tipo = context.contentResolver.getType(uri)
        if (tipo == null || !tipo.startsWith("image/")) throw IOException("El archivo no es una imagen")
        directorio.mkdirs()
        val destino = File(directorio, "${UUID.randomUUID()}.jpg")
        try {
            val entrada = context.contentResolver.openInputStream(uri)
                ?: throw IOException("No se puede abrir la imagen")
            entrada.use { input ->
                destino.outputStream().use { out ->
                    val buffer = ByteArray(8 * 1024)
                    var total = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        total += n
                        if (total > MAX_BYTES) throw IOException("La imagen supera 10 MB")
                        out.write(buffer, 0, n)
                    }
                }
            }
        } catch (e: Exception) {
            destino.delete()
            throw e
        }
        destino.absolutePath
    }

    /** Borra el archivo solo si está dentro de filesDir/carteles. */
    fun borrar(ruta: String) {
        if (ruta.isBlank()) return
        val archivo = File(ruta)
        val base = directorio.canonicalFile
        if (archivo.canonicalFile.parentFile == base) archivo.delete()
    }

    companion object {
        const val MAX_BYTES = 10L * 1024 * 1024
    }
}
