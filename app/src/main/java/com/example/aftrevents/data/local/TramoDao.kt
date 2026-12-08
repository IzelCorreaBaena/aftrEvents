package com.example.aftrevents.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class TramoDao {

    @Insert
    abstract suspend fun insertar(tramo: Tramo): Long

    @Query("SELECT * FROM tramos WHERE eventoId = :eventoId ORDER BY orden ASC, id ASC")
    abstract fun obtenerPorEvento(eventoId: Long): Flow<List<Tramo>>

    @Query("SELECT * FROM tramos WHERE id = :id")
    abstract suspend fun obtenerPorId(id: Long): Tramo?

    /** Tramo activo: el de menor orden con stock. */
    @Query(
        "SELECT * FROM tramos WHERE eventoId = :eventoId AND vendidas < cantidad " +
            "ORDER BY orden ASC, id ASC LIMIT 1"
    )
    abstract suspend fun activoDeEvento(eventoId: Long): Tramo?

    @Query("SELECT COALESCE(MAX(orden), 0) FROM tramos WHERE eventoId = :eventoId")
    abstract suspend fun maxOrden(eventoId: Long): Int

    /** Descuenta stock de forma atómica. Devuelve las filas afectadas (0 = sin stock). */
    @Query("UPDATE tramos SET vendidas = vendidas + :n WHERE id = :tramoId AND vendidas + :n <= cantidad")
    abstract suspend fun descontarStock(tramoId: Long, n: Int): Int

    /** Borra el tramo solo si no tiene ventas. Devuelve las filas afectadas. */
    @Query("DELETE FROM tramos WHERE id = :id AND vendidas = 0")
    abstract suspend fun eliminarSinVentas(id: Long): Int

    /** aforo = suma de cantidades (solo si el evento tiene tramos). */
    @Query(
        "UPDATE eventos SET aforo = (SELECT SUM(cantidad) FROM tramos WHERE eventoId = :eventoId) " +
            "WHERE id = :eventoId AND EXISTS (SELECT 1 FROM tramos WHERE eventoId = :eventoId)"
    )
    abstract suspend fun recalcularAforo(eventoId: Long)

    /** precioDesde = mínimo precio de los tramos no agotados (o de todos si todos están agotados). */
    @Query(
        "UPDATE eventos SET precioDesde = COALESCE(" +
            "(SELECT MIN(precio) FROM tramos WHERE eventoId = :eventoId AND vendidas < cantidad), " +
            "(SELECT MIN(precio) FROM tramos WHERE eventoId = :eventoId), precioDesde) " +
            "WHERE id = :eventoId"
    )
    abstract suspend fun recalcularPrecioDesde(eventoId: Long)

    @Transaction
    open suspend fun insertarYActualizarEvento(tramo: Tramo): Long {
        val orden = if (tramo.orden > 0) tramo.orden else maxOrden(tramo.eventoId) + 1
        val id = insertar(tramo.copy(orden = orden))
        recalcularAforo(tramo.eventoId)
        recalcularPrecioDesde(tramo.eventoId)
        return id
    }

    /** Devuelve false si el tramo tiene ventas (o no existe). */
    @Transaction
    open suspend fun eliminarYActualizarEvento(tramo: Tramo): Boolean {
        if (eliminarSinVentas(tramo.id) == 0) return false
        recalcularAforo(tramo.eventoId)
        recalcularPrecioDesde(tramo.eventoId)
        return true
    }
}
