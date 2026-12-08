package com.example.aftrevents.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface EntradaDao {

    @Insert
    suspend fun insertar(entradas: List<Entrada>): List<Long>

    @Query("SELECT * FROM entradas WHERE codigo = :codigo")
    suspend fun obtenerPorCodigo(codigo: String): Entrada?

    @Transaction
    @Query("SELECT * FROM entradas ORDER BY fechaCompra DESC, id DESC")
    fun misEntradas(): Flow<List<EntradaConEvento>>

    @Query("SELECT * FROM entradas WHERE eventoId = :eventoId ORDER BY fechaCompra DESC, id DESC")
    fun deEvento(eventoId: Long): Flow<List<Entrada>>

    /** VALIDA -> USADA en un único UPDATE condicional. Devuelve filas afectadas (1 = OK). */
    @Query(
        "UPDATE entradas SET estado = 'USADA', fechaValidacion = :ahora " +
            "WHERE codigo = :codigo AND eventoId = :eventoId AND estado = 'VALIDA' " +
            "AND EXISTS (SELECT 1 FROM rrpp WHERE id = :rrppId AND activo = 1 AND eventoId = :eventoId)"
    )
    suspend fun marcarUsada(codigo: String, eventoId: Long, rrppId: Long, ahora: Long): Int
}
