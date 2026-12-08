package com.example.aftrevents.data.seguridad

import com.example.aftrevents.domain.PIN_INTENTOS_ANTES_DE_BLOQUEO
import com.example.aftrevents.domain.aHex
import com.example.aftrevents.domain.algoritmoPbkdf2Disponible
import com.example.aftrevents.domain.deHex
import com.example.aftrevents.domain.duracionBloqueoMs
import com.example.aftrevents.domain.esPinValido
import com.example.aftrevents.domain.hashPin
import com.example.aftrevents.domain.hashesIguales
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.SecureRandom

sealed interface ResultadoPin {
    data object Correcto : ResultadoPin
    data object FormatoInvalido : ResultadoPin
    /** [intentosRestantes] antes de que empiece el bloqueo temporal (0 si ya bloquea). */
    data class Incorrecto(val intentosRestantes: Int) : ResultadoPin
    data class Bloqueado(val restanteMs: Long) : ResultadoPin
    /** Se intentó crear un PIN cuando ya había uno. */
    data object YaExiste : ResultadoPin
    data object SinPin : ResultadoPin
}

/**
 * PIN de organizador que protege la gestión (eventos, RRPP y tramos).
 * - Se guarda solo sal + hash PBKDF2, nunca el PIN.
 * - Tras [PIN_INTENTOS_ANTES_DE_BLOQUEO] fallos seguidos se bloquea con espera creciente;
 *   el contador sobrevive a reinicios de la app.
 * - El desbloqueo vive solo en memoria y caduca a los [duracionSesionMs].
 */
class OrganizadorAuth(
    private val almacen: AlmacenPin,
    private val reloj: () -> Long = System::currentTimeMillis,
    private val iteraciones: Int = ITERACIONES_POR_DEFECTO,
    private val duracionSesionMs: Long = 15 * 60_000L,
    private val random: SecureRandom = SecureRandom()
) {
    private val mutex = Mutex()
    private val _desbloqueadoHasta = MutableStateFlow(0L)
    val desbloqueadoHasta: StateFlow<Long> = _desbloqueadoHasta.asStateFlow()

    private val _tienePin = MutableStateFlow(almacen.leerTexto(K_HASH) != null)
    val tienePin: StateFlow<Boolean> = _tienePin.asStateFlow()

    fun estaDesbloqueado(): Boolean = reloj() < _desbloqueadoHasta.value

    fun bloquear() { _desbloqueadoHasta.value = 0L }

    /** Primer uso: fija el PIN y deja la sesión desbloqueada. */
    suspend fun crearPin(pin: String): ResultadoPin = mutex.withLock {
        if (almacen.leerTexto(K_HASH) != null) return ResultadoPin.YaExiste
        if (!esPinValido(pin)) return ResultadoPin.FormatoInvalido
        guardarPin(pin)
        abrirSesion()
        ResultadoPin.Correcto
    }

    suspend fun verificar(pin: String): ResultadoPin = mutex.withLock { verificarSinLock(pin) }

    /** Cambia el PIN exigiendo el actual (con el mismo control de intentos). */
    suspend fun cambiarPin(actual: String, nuevo: String): ResultadoPin = mutex.withLock {
        if (!esPinValido(nuevo)) return ResultadoPin.FormatoInvalido
        val r = verificarSinLock(actual)
        if (r != ResultadoPin.Correcto) return r
        guardarPin(nuevo)
        ResultadoPin.Correcto
    }

    /** Milisegundos de bloqueo pendientes (0 si se puede intentar). */
    fun bloqueoRestanteMs(): Long = (almacen.leerLong(K_BLOQUEADO_HASTA) - reloj()).coerceAtLeast(0L)

    private suspend fun verificarSinLock(pin: String): ResultadoPin {
        val hashGuardado = almacen.leerTexto(K_HASH) ?: return ResultadoPin.SinPin
        val sal = almacen.leerTexto(K_SAL) ?: return ResultadoPin.SinPin
        val algoritmo = almacen.leerTexto(K_ALGORITMO) ?: return ResultadoPin.SinPin
        val iter = almacen.leerLong(K_ITERACIONES).toInt()

        val restante = bloqueoRestanteMs()
        if (restante > 0) return ResultadoPin.Bloqueado(restante)
        // Un formato inválido también cuenta como fallo (no da pistas sobre el PIN)
        val correcto = esPinValido(pin) && withContext(Dispatchers.Default) {
            hashesIguales(hashPin(pin, sal.deHex(), iter, algoritmo), hashGuardado.deHex())
        }
        if (correcto) {
            almacen.escribir(mapOf(K_FALLOS to 0L, K_BLOQUEADO_HASTA to 0L))
            abrirSesion()
            return ResultadoPin.Correcto
        }
        val fallos = almacen.leerLong(K_FALLOS).toInt() + 1
        val bloqueo = duracionBloqueoMs(fallos)
        almacen.escribir(
            mapOf(
                K_FALLOS to fallos.toLong(),
                K_BLOQUEADO_HASTA to if (bloqueo > 0) reloj() + bloqueo else 0L
            )
        )
        return if (bloqueo > 0) ResultadoPin.Bloqueado(bloqueo)
        else ResultadoPin.Incorrecto(PIN_INTENTOS_ANTES_DE_BLOQUEO - fallos)
    }

    private suspend fun guardarPin(pin: String) {
        val sal = ByteArray(16).also(random::nextBytes)
        val algoritmo = algoritmoPbkdf2Disponible()
        val hash = withContext(Dispatchers.Default) { hashPin(pin, sal, iteraciones, algoritmo) }
        almacen.escribir(
            mapOf(
                K_SAL to sal.aHex(),
                K_HASH to hash.aHex(),
                K_ALGORITMO to algoritmo,
                K_ITERACIONES to iteraciones.toLong(),
                K_FALLOS to 0L,
                K_BLOQUEADO_HASTA to 0L
            )
        )
        _tienePin.value = true
    }

    private fun abrirSesion() { _desbloqueadoHasta.value = reloj() + duracionSesionMs }

    companion object {
        const val ITERACIONES_POR_DEFECTO = 100_000
        private const val K_SAL = "sal"
        private const val K_HASH = "hash"
        private const val K_ALGORITMO = "algoritmo"
        private const val K_ITERACIONES = "iteraciones"
        private const val K_FALLOS = "fallos"
        private const val K_BLOQUEADO_HASTA = "bloqueado_hasta"
    }
}
