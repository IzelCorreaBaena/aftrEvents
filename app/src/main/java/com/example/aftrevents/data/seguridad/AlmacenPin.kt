package com.example.aftrevents.data.seguridad

import android.content.Context

/** Almacén clave-valor mínimo para el PIN; en tests se sustituye por uno en memoria. */
interface AlmacenPin {
    fun leerTexto(clave: String): String?
    fun leerLong(clave: String): Long
    fun escribir(valores: Map<String, Any?>)
}

/**
 * SharedPreferences privadas de la app. Solo guarda la sal y el hash del PIN (nunca el PIN),
 * y el contador de fallos. El backup está desactivado en el manifest.
 */
class PreferenciasAlmacenPin(context: Context) : AlmacenPin {
    private val prefs = context.getSharedPreferences("organizador_pin", Context.MODE_PRIVATE)

    override fun leerTexto(clave: String): String? = prefs.getString(clave, null)
    override fun leerLong(clave: String): Long = prefs.getLong(clave, 0L)

    override fun escribir(valores: Map<String, Any?>) {
        val editor = prefs.edit()
        for ((clave, valor) in valores) {
            when (valor) {
                null -> editor.remove(clave)
                is String -> editor.putString(clave, valor)
                is Long -> editor.putLong(clave, valor)
                is Int -> editor.putLong(clave, valor.toLong())
                else -> error("Tipo no soportado para $clave")
            }
        }
        // commit (síncrono): el contador de fallos debe quedar guardado antes de responder
        editor.commit()
    }
}
