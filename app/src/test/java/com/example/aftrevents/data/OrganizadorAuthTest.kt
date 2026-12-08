package com.example.aftrevents.data

import com.example.aftrevents.data.seguridad.AlmacenPin
import com.example.aftrevents.data.seguridad.OrganizadorAuth
import com.example.aftrevents.data.seguridad.ResultadoPin
import com.example.aftrevents.domain.PIN_INTENTOS_ANTES_DE_BLOQUEO
import com.example.aftrevents.domain.duracionBloqueoMs
import com.example.aftrevents.domain.esPinValido
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrganizadorAuthTest {

    private class AlmacenMemoria : AlmacenPin {
        val datos = mutableMapOf<String, Any>()
        override fun leerTexto(clave: String) = datos[clave] as String?
        override fun leerLong(clave: String) = (datos[clave] as Long?) ?: 0L
        override fun escribir(valores: Map<String, Any?>) {
            valores.forEach { (k, v) -> if (v == null) datos.remove(k) else datos[k] = v }
        }
    }

    private var ahora = 1_000_000L
    private val almacen = AlmacenMemoria()
    private fun auth() = OrganizadorAuth(almacen, reloj = { ahora }, iteraciones = 1_000, duracionSesionMs = 60_000)

    @Test
    fun formatoDelPin() {
        assertTrue(esPinValido("1234"))
        assertTrue(esPinValido("12345678"))
        assertFalse(esPinValido("123"))
        assertFalse(esPinValido("123456789"))
        assertFalse(esPinValido("12a4"))
        assertFalse(esPinValido(""))
    }

    @Test
    fun crearPinGuardaSoloHashYAbreSesion() = runTest {
        val a = auth()
        assertFalse(a.tienePin.value)
        assertEquals(ResultadoPin.Correcto, a.crearPin("2468"))
        assertTrue(a.tienePin.value)
        assertTrue(a.estaDesbloqueado())
        assertFalse("El PIN no se guarda en claro", almacen.datos.values.any { it == "2468" })
        // No se puede sobrescribir creando otro
        assertEquals(ResultadoPin.YaExiste, a.crearPin("1111"))
    }

    @Test
    fun crearPinConFormatoInvalido() = runTest {
        val a = auth()
        assertEquals(ResultadoPin.FormatoInvalido, a.crearPin("12"))
        assertFalse(a.tienePin.value)
    }

    @Test
    fun verificarCorrectoEIncorrecto() = runTest {
        auth().crearPin("2468")
        val a = auth() // nueva instancia = app reiniciada: sesión cerrada
        assertTrue(a.tienePin.value)
        assertFalse(a.estaDesbloqueado())
        assertEquals(ResultadoPin.Incorrecto(PIN_INTENTOS_ANTES_DE_BLOQUEO - 1), a.verificar("0000"))
        assertFalse(a.estaDesbloqueado())
        assertEquals(ResultadoPin.Correcto, a.verificar("2468"))
        assertTrue(a.estaDesbloqueado())
    }

    @Test
    fun sinPinNoSePuedeVerificar() = runTest {
        assertEquals(ResultadoPin.SinPin, auth().verificar("1234"))
    }

    @Test
    fun laSesionCaducaYSePuedeBloquear() = runTest {
        val a = auth()
        a.crearPin("2468")
        ahora += 59_999
        assertTrue(a.estaDesbloqueado())
        ahora += 1
        assertFalse(a.estaDesbloqueado())
        a.verificar("2468")
        a.bloquear()
        assertFalse(a.estaDesbloqueado())
    }

    @Test
    fun bloqueoTrasFallosSeguidosYPersisteAlReiniciar() = runTest {
        auth().crearPin("2468")
        val a = auth()
        repeat(PIN_INTENTOS_ANTES_DE_BLOQUEO - 1) { a.verificar("0000") }
        val r = a.verificar("0000")
        assertTrue(r is ResultadoPin.Bloqueado)
        // Ni siquiera el PIN correcto entra durante el bloqueo, tampoco tras reiniciar la app
        assertTrue(auth().verificar("2468") is ResultadoPin.Bloqueado)
        assertFalse(a.estaDesbloqueado())
        // Pasado el bloqueo, el correcto entra y resetea el contador
        ahora += duracionBloqueoMs(PIN_INTENTOS_ANTES_DE_BLOQUEO)
        assertEquals(ResultadoPin.Correcto, a.verificar("2468"))
        assertEquals(ResultadoPin.Incorrecto(PIN_INTENTOS_ANTES_DE_BLOQUEO - 1), a.verificar("0000"))
    }

    @Test
    fun bloqueoCreceYTieneTope() {
        assertEquals(0L, duracionBloqueoMs(PIN_INTENTOS_ANTES_DE_BLOQUEO - 1))
        assertEquals(30_000L, duracionBloqueoMs(PIN_INTENTOS_ANTES_DE_BLOQUEO))
        assertEquals(60_000L, duracionBloqueoMs(PIN_INTENTOS_ANTES_DE_BLOQUEO + 1))
        assertEquals(15 * 60_000L, duracionBloqueoMs(PIN_INTENTOS_ANTES_DE_BLOQUEO + 50))
    }

    @Test
    fun cambiarPinExigeElActual() = runTest {
        val a = auth()
        a.crearPin("2468")
        assertTrue(a.cambiarPin("0000", "1357") is ResultadoPin.Incorrecto)
        assertEquals(ResultadoPin.FormatoInvalido, a.cambiarPin("2468", "12"))
        assertEquals(ResultadoPin.Correcto, a.cambiarPin("2468", "1357"))
        val b = auth()
        assertTrue(b.verificar("2468") is ResultadoPin.Incorrecto)
        assertEquals(ResultadoPin.Correcto, b.verificar("1357"))
    }

    @Test
    fun mismaPinDistintaSalDaHashDistinto() = runTest {
        val otro = AlmacenMemoria()
        auth().crearPin("2468")
        OrganizadorAuth(otro, reloj = { ahora }, iteraciones = 1_000).crearPin("2468")
        assertNotEquals(almacen.datos["hash"], otro.datos["hash"])
    }
}
