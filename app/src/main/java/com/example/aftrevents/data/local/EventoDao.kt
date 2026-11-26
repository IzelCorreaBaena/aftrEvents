package com.example.aftrevents.data.local


import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface EventoDao {

    @Insert
    suspend fun insertar(evento: Evento): Long

    @Update
    suspend fun actualizar(evento: Evento)

    @Delete
    suspend fun eliminar(evento: Evento)

    @Query("SELECT * FROM eventos ORDER BY fecha ASC")
    fun obtenerTodos(): Flow<List<Evento>>

    @Query("SELECT * FROM eventos WHERE id = :id")
    fun obtenerPorId(id: Long): Flow<Evento?>

    @Query("SELECT * FROM eventos WHERE nombre = :nombre")
    fun obtenerPorNombre(nombre: String): Flow<Evento?>

    @Query("SELECT * FROM eventos WHERE entradasCompradas > 0")
    fun obtenerConEntradas(): Flow<List<Evento>>

    @Query("SELECT COUNT(*) FROM eventos")
    suspend fun contar(): Int


}