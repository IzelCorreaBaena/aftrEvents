package com.example.aftrevents.data

import com.example.aftrevents.data.local.Entrada
import com.example.aftrevents.data.local.EntradaConEvento
import com.example.aftrevents.data.local.EntradaDao
import com.example.aftrevents.data.local.EstadoEntrada
import com.example.aftrevents.data.local.Rrpp
import com.example.aftrevents.data.local.RrppDao
import com.example.aftrevents.data.local.Tramo
import com.example.aftrevents.data.local.TramoDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** EntradaDao en memoria que reproduce el UPDATE condicional de marcarUsada. */
class FakeEntradaDao(private val rrppDao: FakeRrppDao? = null) : EntradaDao {
    val entradas = mutableMapOf<String, Entrada>()
    private val lock = Any()
    private var nextId = 1L

    override suspend fun insertar(entradas: List<Entrada>): List<Long> = synchronized(lock) {
        entradas.map {
            val id = nextId++
            this.entradas[it.codigo] = it.copy(id = id)
            id
        }
    }

    override suspend fun obtenerPorCodigo(codigo: String): Entrada? = synchronized(lock) { entradas[codigo] }

    override fun misEntradas(): Flow<List<EntradaConEvento>> = flowOf(emptyList())

    override fun deEvento(eventoId: Long): Flow<List<Entrada>> =
        flowOf(entradas.values.filter { it.eventoId == eventoId })

    override suspend fun marcarUsada(codigo: String, eventoId: Long, rrppId: Long, ahora: Long): Int = synchronized(lock) {
        val r = rrppDao?.datos?.get(rrppId)
        val autorizado = rrppDao == null || (r != null && r.activo && r.eventoId == eventoId)
        val e = entradas[codigo]
        if (!autorizado || e == null || e.eventoId != eventoId || e.estado != EstadoEntrada.VALIDA) {
            0
        } else {
            entradas[codigo] = e.copy(estado = EstadoEntrada.USADA, fechaValidacion = ahora)
            1
        }
    }
}

class FakeRrppDao(vararg rrpps: Rrpp) : RrppDao {
    val datos = rrpps.associateBy { it.id }.toMutableMap()

    override suspend fun insertar(rrpp: Rrpp): Long { datos[rrpp.id] = rrpp; return rrpp.id }
    override suspend fun actualizar(rrpp: Rrpp) { datos[rrpp.id] = rrpp }
    override suspend fun eliminar(rrpp: Rrpp) { datos.remove(rrpp.id) }
    override fun obtenerPorEvento(eventoId: Long): Flow<List<Rrpp>> =
        flowOf(datos.values.filter { it.eventoId == eventoId })
    override fun obtenerPorId(id: Long): Flow<Rrpp?> = flowOf(datos[id])
    override suspend fun buscarPorEmailYTelefono(email: String, telefono: String): Rrpp? =
        datos.values.firstOrNull { it.email == email && it.telefono == telefono }
    override suspend fun obtenerPorEmail(email: String): Rrpp? = datos.values.firstOrNull { it.email == email }
    override suspend fun obtenerSuspend(id: Long): Rrpp? = datos[id]
    override suspend fun fijarActivo(id: Long, activo: Boolean): Int {
        val r = datos[id] ?: return 0
        datos[id] = r.copy(activo = activo)
        return 1
    }
    override suspend fun sumarVentas(id: Long, n: Int): Int {
        val r = datos[id]?.takeIf { it.activo } ?: return 0
        datos[id] = r.copy(entradasVendidas = r.entradasVendidas + n)
        return 1
    }
}

/** TramoDao en memoria; solo implementa lo necesario, descontarStock replica el SQL. */
class FakeTramoDao(vararg tramos: Tramo) : TramoDao() {
    val datos = tramos.associateBy { it.id }.toMutableMap()

    override suspend fun insertar(tramo: Tramo): Long { datos[tramo.id] = tramo; return tramo.id }
    override fun obtenerPorEvento(eventoId: Long): Flow<List<Tramo>> =
        flowOf(datos.values.filter { it.eventoId == eventoId }.sortedBy { it.orden })
    override suspend fun obtenerPorId(id: Long): Tramo? = datos[id]
    override suspend fun activoDeEvento(eventoId: Long): Tramo? =
        datos.values.filter { it.eventoId == eventoId && it.vendidas < it.cantidad }
            .minWithOrNull(compareBy({ it.orden }, { it.id }))
    override suspend fun maxOrden(eventoId: Long): Int =
        datos.values.filter { it.eventoId == eventoId }.maxOfOrNull { it.orden } ?: 0

    private val lock = Any()

    override suspend fun descontarStock(tramoId: Long, n: Int): Int = synchronized(lock) {
        val t = datos[tramoId]
        if (t == null || t.vendidas + n > t.cantidad) {
            0
        } else {
            datos[tramoId] = t.copy(vendidas = t.vendidas + n)
            1
        }
    }

    override suspend fun eliminarSinVentas(id: Long): Int {
        val t = datos[id] ?: return 0
        if (t.vendidas != 0) return 0
        datos.remove(id)
        return 1
    }
    override suspend fun recalcularAforo(eventoId: Long) {}
    override suspend fun recalcularPrecioDesde(eventoId: Long) {}
}
