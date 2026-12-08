package com.example.aftrevents.data.repository

import androidx.room.withTransaction
import com.example.aftrevents.data.local.AftrDatabase
import com.example.aftrevents.data.local.Entrada
import com.example.aftrevents.data.local.EstadoEntrada
import com.example.aftrevents.domain.DatosAsistente
import com.example.aftrevents.domain.ResultadoCompra
import com.example.aftrevents.domain.normalizarDocumento
import com.example.aftrevents.domain.validarAsistentes
import com.example.aftrevents.domain.validarCantidad
import java.util.UUID

class CompraRepository(
    private val db: AftrDatabase,
    private val reloj: () -> Long = System::currentTimeMillis
) {
    /**
     * Compra atómica: una única transacción. Es la defensa real de las reglas
     * (límite de entradas, stock, datos del asistente).
     */
    suspend fun comprar(
        eventoId: Long,
        tramoId: Long,
        asistentes: List<DatosAsistente>,
        rrppId: Long? = null
    ): ResultadoCompra {
        val cantidad = asistentes.size
        if (!validarCantidad(cantidad).esValida) return ResultadoCompra.CantidadInvalida
        val errores = validarAsistentes(asistentes)
        if (errores.isNotEmpty()) return ResultadoCompra.DatosInvalidos(errores)

        val eventoDao = db.eventoDao()
        val tramoDao = db.tramoDao()
        val entradaDao = db.entradaDao()
        val rrppDao = db.rrppDao()

        return db.withTransaction {
            if (eventoDao.obtenerSuspend(eventoId) == null) return@withTransaction ResultadoCompra.EventoInexistente

            val tramo = tramoDao.obtenerPorId(tramoId)
            if (tramo == null || tramo.eventoId != eventoId) return@withTransaction ResultadoCompra.TramoAgotado
            if (tramo.agotado()) return@withTransaction ResultadoCompra.TramoAgotado
            val activo = tramoDao.activoDeEvento(eventoId)
            if (activo == null || activo.id != tramo.id) return@withTransaction ResultadoCompra.TramoAgotado
            if (tramo.restantes() < cantidad) return@withTransaction ResultadoCompra.SinStock(tramo.restantes())

            if (tramoDao.descontarStock(tramo.id, cantidad) == 0) {
                val restantes = tramoDao.obtenerPorId(tramo.id)?.restantes() ?: 0
                return@withTransaction ResultadoCompra.SinStock(restantes.coerceAtLeast(0))
            }

            // Atribución: solo si el RRPP existe, está activo y es de este evento.
            val rrpp = rrppId?.let { rrppDao.obtenerSuspend(it) }
            val rrppValido = rrpp?.takeIf { it.activo && it.eventoId == eventoId }?.id

            val ahora = reloj()
            val entradas = asistentes.map { a ->
                Entrada(
                    codigo = UUID.randomUUID().toString(),
                    eventoId = eventoId,
                    tramoId = tramo.id,
                    rrppId = rrppValido,
                    nombre = a.nombre.trim(),
                    apellidos = a.apellidos.trim(),
                    documento = normalizarDocumento(a.documento),
                    email = a.email.trim().lowercase(),
                    precioPagado = tramo.precio,
                    estado = EstadoEntrada.VALIDA,
                    fechaCompra = ahora
                )
            }
            val ids = entradaDao.insertar(entradas)
            eventoDao.sumarEntradasCompradas(eventoId, cantidad)
            tramoDao.recalcularPrecioDesde(eventoId)
            if (rrppValido != null) rrppDao.sumarVentas(rrppValido, cantidad)

            ResultadoCompra.Exito(entradas.mapIndexed { i, e -> e.copy(id = ids[i]) })
        }
    }
}
