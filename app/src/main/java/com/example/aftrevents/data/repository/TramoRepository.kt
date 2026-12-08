package com.example.aftrevents.data.repository

import com.example.aftrevents.data.local.Tramo
import com.example.aftrevents.data.local.TramoDao
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

class TramoRepository(private val tramoDao: TramoDao) {

    fun deEvento(eventoId: Long): Flow<List<Tramo>> = tramoDao.obtenerPorEvento(eventoId)

    /** Crea el tramo y mantiene coherentes aforo y precioDesde del evento. */
    suspend fun crear(tramo: Tramo): Result<Long> {
        if (tramo.nombre.isBlank()) return Result.failure(IllegalArgumentException("Nombre vacío"))
        if (tramo.precio.isNaN() || tramo.precio.isInfinite() || tramo.precio < 0) {
            return Result.failure(IllegalArgumentException("Precio inválido"))
        }
        if (tramo.cantidad < 1) return Result.failure(IllegalArgumentException("Cantidad inválida"))
        return try {
            Result.success(tramoDao.insertarYActualizarEvento(tramo.copy(nombre = tramo.nombre.trim(), vendidas = 0)))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** false si ya tiene ventas (o no existe). */
    suspend fun eliminar(tramo: Tramo): Boolean = tramoDao.eliminarYActualizarEvento(tramo)
}
