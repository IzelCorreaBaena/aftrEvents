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

    /** Borra solo si no hay entradas vendidas. Devuelve filas borradas (0 = bloqueado o inexistente). */
    @Query("DELETE FROM eventos WHERE id = :id AND entradasCompradas = 0")
    suspend fun eliminarSinEntradas(id: Long): Int

    @Query("SELECT * FROM eventos ORDER BY fecha ASC")
    fun obtenerTodos(): Flow<List<Evento>>

    @Query("SELECT * FROM eventos WHERE id = :id")
    fun obtenerPorId(id: Long): Flow<Evento?>

    @Query("SELECT * FROM eventos WHERE nombre = :nombre")
    fun obtenerPorNombre(nombre: String): Flow<Evento?>

    @Query("SELECT * FROM eventos WHERE entradasCompradas > 0")
    fun obtenerConEntradas(): Flow<List<Evento>>

    @Query("SELECT * FROM eventos WHERE id = :id")
    suspend fun obtenerSuspend(id: Long): Evento?

    /** Incremento atómico del contador agregado. */
    @Query("UPDATE eventos SET entradasCompradas = entradasCompradas + :n WHERE id = :id")
    suspend fun sumarEntradasCompradas(id: Long, n: Int)

    /**
     * Actualiza la ficha SIN tocar entradasCompradas (contador atómico) y, si el evento tiene
     * tramos, sin tocar aforo ni precioDesde (derivados de los tramos). Evita lost updates
     * cuando el formulario guarda un Evento obsoleto.
     */
    @Query(
        "UPDATE eventos SET nombre = :nombre, descripcion = :descripcion, fecha = :fecha, " +
            "horaInicio = :horaInicio, horaFin = :horaFin, lugar = :lugar, lineUp = :lineUp, " +
            "imagen = :imagen, soloMayores18 = :soloMayores18, destacado = :destacado, " +
            "aforo = CASE WHEN EXISTS (SELECT 1 FROM tramos WHERE eventoId = :id) THEN aforo ELSE :aforo END, " +
            "precioDesde = CASE WHEN EXISTS (SELECT 1 FROM tramos WHERE eventoId = :id) THEN precioDesde ELSE :precioDesde END " +
            "WHERE id = :id"
    )
    suspend fun actualizarFicha(
        id: Long, nombre: String, descripcion: String, fecha: String,
        horaInicio: String, horaFin: String, lugar: String, lineUp: String,
        imagen: String, soloMayores18: Boolean, destacado: Boolean,
        aforo: Int, precioDesde: Double
    ): Int

    @Query("SELECT COUNT(*) FROM eventos")
    suspend fun contar(): Int


}