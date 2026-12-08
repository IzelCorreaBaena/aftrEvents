package com.example.aftrevents.data

import com.example.aftrevents.data.local.Entrada
import com.example.aftrevents.data.local.EstadoEntrada
import com.example.aftrevents.data.local.Rrpp
import com.example.aftrevents.data.repository.EntradaRepository
import com.example.aftrevents.domain.ResultadoValidacion
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ValidacionEntradaTest {

    private val rrppActivo = Rrpp(1, 10, "A", "B", "a@b.com", "600", 1.0)
    private val rrppInactivo = Rrpp(2, 10, "C", "D", "c@d.com", "601", 1.0, activo = false)
    private val rrppOtroEvento = Rrpp(3, 99, "E", "F", "e@f.com", "602", 1.0)

    private lateinit var entradaDao: FakeEntradaDao
    private lateinit var repo: EntradaRepository

    private fun entrada(codigo: String, eventoId: Long = 10) = Entrada(
        codigo = codigo, eventoId = eventoId, tramoId = 1, nombre = "n", apellidos = "a",
        documento = "12345678Z", email = "x@y.com", precioPagado = 5.0, fechaCompra = 1L
    )

    @Before fun setUp() = runBlocking {
        val rrppDao = FakeRrppDao(rrppActivo, rrppInactivo, rrppOtroEvento)
        entradaDao = FakeEntradaDao(rrppDao)
        entradaDao.insertar(listOf(entrada("abc"), entrada("otro", eventoId = 99)))
        repo = EntradaRepository(entradaDao, rrppDao) { 1234L }
    }

    @Test fun primeraValidacionEsValidaYMarcaUsada() = runTest {
        val r = repo.validar("abc", 10, 1)
        assertTrue(r is ResultadoValidacion.Valida)
        val guardada = entradaDao.entradas.getValue("abc")
        assertEquals(EstadoEntrada.USADA, guardada.estado)
        assertEquals(1234L, guardada.fechaValidacion)
    }

    @Test fun segundaValidacionEsYaUsadaConLaFechaOriginal() = runTest {
        repo.validar("abc", 10, 1)
        assertEquals(ResultadoValidacion.YaUsada(1234L), repo.validar("abc", 10, 1))
    }

    @Test fun codigoConEspaciosSeLimpia() = runTest {
        assertTrue(repo.validar("  abc \n", 10, 1) is ResultadoValidacion.Valida)
    }

    @Test fun codigoInexistente() = runTest {
        assertEquals(ResultadoValidacion.NoExiste, repo.validar("zzz", 10, 1))
    }

    @Test fun entradaDeOtroEventoNoSeConsume() = runTest {
        assertEquals(ResultadoValidacion.OtroEvento, repo.validar("otro", 10, 1))
        assertEquals(EstadoEntrada.VALIDA, entradaDao.entradas.getValue("otro").estado)
    }

    @Test fun rrppInexistenteInactivoOAjenoNoAutorizado() = runTest {
        assertEquals(ResultadoValidacion.NoAutorizado, repo.validar("abc", 10, 404))
        assertEquals(ResultadoValidacion.NoAutorizado, repo.validar("abc", 10, 2))
        assertEquals(ResultadoValidacion.NoAutorizado, repo.validar("abc", 10, 3))
        assertEquals(EstadoEntrada.VALIDA, entradaDao.entradas.getValue("abc").estado)
    }

    @Test fun validacionesConcurrentesSoloUnaTieneExito() = runTest {
        val resultados = (1..50).map { async { repo.validar("abc", 10, 1) } }.awaitAll()
        assertEquals(1, resultados.count { it is ResultadoValidacion.Valida })
        assertEquals(49, resultados.count { it is ResultadoValidacion.YaUsada })
    }
}
