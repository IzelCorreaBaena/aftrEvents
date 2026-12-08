package com.example.aftrevents.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface RrppDao {

    @Insert
    suspend fun insertar(rrpp: Rrpp): Long

    @Update
    suspend fun actualizar(rrpp: Rrpp)

    @Delete
    suspend fun eliminar(rrpp: Rrpp)

    @Query("SELECT * FROM rrpp WHERE eventoId = :eventoId ORDER BY entradasVendidas DESC")
    fun obtenerPorEvento(eventoId: Long): Flow<List<Rrpp>>

    @Query("SELECT * FROM rrpp WHERE id = :id")
    fun obtenerPorId(id: Long): Flow<Rrpp?>

    @Query("SELECT * FROM rrpp WHERE email = :email AND telefono = :telefono")
    suspend fun buscarPorEmailYTelefono(email: String, telefono: String): Rrpp?

    @Query("SELECT * FROM rrpp WHERE email = :email")
    suspend fun obtenerPorEmail(email: String): Rrpp?

    @Query("SELECT * FROM rrpp WHERE id = :id")
    suspend fun obtenerSuspend(id: Long): Rrpp?

    /** Suma ventas de forma atómica; solo si el RRPP está activo. Devuelve filas afectadas. */
    @Query("UPDATE rrpp SET entradasVendidas = entradasVendidas + :n WHERE id = :id AND activo = 1")
    suspend fun sumarVentas(id: Long, n: Int): Int

    /** Cambia solo el flag activo (no pisa entradasVendidas). */
    @Query("UPDATE rrpp SET activo = :activo WHERE id = :id")
    suspend fun fijarActivo(id: Long, activo: Boolean): Int

}
