package com.example.aftrevents.data

import com.example.aftrevents.data.local.Tramo
import com.example.aftrevents.data.repository.TramoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * CompraRepository usa db.withTransaction (Room), no testeable en JVM sin Robolectric.
 * Aquí se prueba el contrato atómico de TramoDao.descontarStock con un fake que replica el SQL
 * y el modelo Tramo. El SQL real queda para un test instrumentado.
 */
class StockTramoTest {

    private fun tramo(cantidad: Int, vendidas: Int = 0, id: Long = 1, orden: Int = 1) =
        Tramo(id = id, eventoId = 10, nombre = "T$id", precio = 10.0, cantidad = cantidad, vendidas = vendidas, orden = orden)

    @Test fun restantesYAgotado() {
        assertEquals(3, tramo(10, 7).restantes())
        assertFalse(tramo(10, 9).agotado())
        assertTrue(tramo(10, 10).agotado())
    }

    @Test fun descontarDentroDelStockFunciona() = runTest {
        val dao = FakeTramoDao(tramo(10))
        assertEquals(1, dao.descontarStock(1, 10))
        assertEquals(10, dao.obtenerPorId(1)!!.vendidas)
    }

    @Test fun descontarMasDelStockNoModificaNada() = runTest {
        val dao = FakeTramoDao(tramo(10, 8))
        assertEquals(0, dao.descontarStock(1, 3))
        assertEquals(8, dao.obtenerPorId(1)!!.vendidas)
    }

    @Test fun tramoInexistenteDevuelveCero() = runTest {
        assertEquals(0, FakeTramoDao().descontarStock(5, 1))
    }

    @Test fun sinSobreventaConCompetenciaDeHilos() = runBlocking {
        val dao = FakeTramoDao(tramo(100))
        val exitos = (1..60).map {
            async(Dispatchers.Default) { dao.descontarStock(1, 3) }
        }.awaitAll().sum()
        val t = dao.obtenerPorId(1)!!
        assertEquals(33, exitos) // 33 * 3 = 99 <= 100, el resto rechazado
        assertEquals(99, t.vendidas)
        assertTrue(t.vendidas <= t.cantidad)
    }

    @Test fun tramoActivoEsElDeMenorOrdenConStock() = runTest {
        val dao = FakeTramoDao(tramo(5, 5, id = 1, orden = 1), tramo(5, id = 2, orden = 2), tramo(5, id = 3, orden = 3))
        assertEquals(2L, dao.activoDeEvento(10)!!.id)
        dao.descontarStock(2, 5)
        assertEquals(3L, dao.activoDeEvento(10)!!.id)
        dao.descontarStock(3, 5)
        assertEquals(null, dao.activoDeEvento(10))
    }

    @Test fun crearTramoRechazaDatosInvalidos() = runTest {
        val repo = TramoRepository(FakeTramoDao())
        assertTrue(repo.crear(tramo(10).copy(nombre = " ")).isFailure)
        assertTrue(repo.crear(tramo(10).copy(precio = -1.0)).isFailure)
        assertTrue(repo.crear(tramo(10).copy(precio = Double.NaN)).isFailure)
        assertTrue(repo.crear(tramo(0)).isFailure)
    }
}
