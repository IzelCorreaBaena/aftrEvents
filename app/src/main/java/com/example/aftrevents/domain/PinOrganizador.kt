package com.example.aftrevents.domain

import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

// Reglas del PIN de organizador. Kotlin puro (sin android.*) para poder testearlo en JVM.

const val PIN_LONGITUD_MIN = 4
const val PIN_LONGITUD_MAX = 8

/** Fallos seguidos permitidos antes de empezar a bloquear. */
const val PIN_INTENTOS_ANTES_DE_BLOQUEO = 5

private const val BLOQUEO_BASE_MS = 30_000L
private const val BLOQUEO_MAX_MS = 15 * 60_000L

fun esPinValido(pin: String): Boolean =
    pin.length in PIN_LONGITUD_MIN..PIN_LONGITUD_MAX && pin.all { it in '0'..'9' }

/**
 * Tiempo de bloqueo tras [fallos] intentos fallidos seguidos.
 * Hasta el 4º fallo no hay bloqueo; en el 5º, 30 s; luego se duplica en cada fallo (máx. 15 min).
 */
fun duracionBloqueoMs(fallos: Int): Long {
    if (fallos < PIN_INTENTOS_ANTES_DE_BLOQUEO) return 0L
    val exponente = (fallos - PIN_INTENTOS_ANTES_DE_BLOQUEO).coerceAtMost(10)
    return (BLOQUEO_BASE_MS shl exponente).coerceAtMost(BLOQUEO_MAX_MS)
}

/** Algoritmos PBKDF2 por preferencia. SHA256 existe desde Android 8 (API 26); SHA1 en todas. */
val ALGORITMOS_PBKDF2 = listOf("PBKDF2WithHmacSHA256", "PBKDF2WithHmacSHA1")

fun algoritmoPbkdf2Disponible(): String = ALGORITMOS_PBKDF2.first { alg ->
    try { SecretKeyFactory.getInstance(alg); true } catch (_: NoSuchAlgorithmException) { false }
}

fun hashPin(pin: String, sal: ByteArray, iteraciones: Int, algoritmo: String): ByteArray {
    val spec = PBEKeySpec(pin.toCharArray(), sal, iteraciones, 256)
    try {
        return SecretKeyFactory.getInstance(algoritmo).generateSecret(spec).encoded
    } finally {
        spec.clearPassword()
    }
}

/** Comparación en tiempo constante. */
fun hashesIguales(a: ByteArray, b: ByteArray): Boolean = MessageDigest.isEqual(a, b)

fun ByteArray.aHex(): String = joinToString("") { "%02x".format(it) }

fun String.deHex(): ByteArray {
    require(length % 2 == 0) { "Hex inválido" }
    return ByteArray(length / 2) { i -> substring(i * 2, i * 2 + 2).toInt(16).toByte() }
}
