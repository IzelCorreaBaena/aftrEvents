package com.example.aftrevents.data.repository

import kotlinx.coroutines.flow.Flow
import com.example.aftrevents.data.local.Evento
import com.example.aftrevents.data.local.EventoDao
import com.example.aftrevents.data.local.Tramo
import com.example.aftrevents.data.local.TramoDao

class EventoRepository(
    private val eventoDao: EventoDao,
    private val tramoDao: TramoDao
) {
    val eventos: Flow<List<Evento>> = eventoDao.obtenerTodos()

    fun evento(id: Long): Flow<Evento?> = eventoDao.obtenerPorId(id)

    val conEntradas: Flow<List<Evento>> = eventoDao.obtenerConEntradas()

    /** Inserta o actualiza el evento y devuelve su id. */
    suspend fun guardar(evento: Evento): Long {
        if (evento.id == 0L) return eventoDao.insertar(evento)
        actualizar(evento)
        return evento.id
    }
    // No pisa entradasCompradas ni (con tramos) aforo/precioDesde: ver EventoDao.actualizarFicha.
    suspend fun actualizar(evento: Evento) {
        eventoDao.actualizarFicha(
            evento.id, evento.nombre, evento.descripcion, evento.fecha,
            evento.horaInicio, evento.horaFin, evento.lugar, evento.lineUp,
            evento.imagen, evento.soloMayores18, evento.destacado,
            evento.aforo, evento.precioDesde
        )
    }
    /** false si el evento tiene entradas vendidas (no se borra) o ya no existe. */
    suspend fun eliminar(evento: Evento): Boolean = eventoDao.eliminarSinEntradas(evento.id) > 0

    private suspend fun insertarConTramos(evento: Evento, tramos: List<Triple<String, Double, Int>>) {
        val id = eventoDao.insertar(evento)
        tramos.forEachIndexed { i, (nombre, precio, cantidad) ->
            tramoDao.insertar(
                Tramo(eventoId = id, nombre = nombre, precio = precio, cantidad = cantidad, orden = i + 1)
            )
        }
    }

    suspend fun cargarEjemplosSiVacia() {
        if (eventoDao.contar() == 0) {
            insertarConTramos(
                Evento(
                    nombre = "Afterdark · Xmas Edition",
                    descripcion = "Fiesta de Navidad hasta el amanecer.",
                    fecha = "2026-12-19", horaInicio = "23:00", horaFin = "06:00",
                    lugar = "Sala Apolo", lineUp = "DJ Nova\nKairo\nLuna B2B Sol",
                    precioDesde = 15.0, aforo = 300, entradasCompradas = 0, imagen = "",
                    destacado = true
                ),
                listOf(Triple("Early bird", 15.0, 100), Triple("General", 20.0, 200))
            )
            insertarConTramos(
                Evento(
                    nombre = "Neon Nights",
                    descripcion = "Techno y luces en la nave industrial.",
                    fecha = "2026-12-31", horaInicio = "00:00", horaFin = "08:00",
                    lugar = "Nave 9", lineUp = "Vega\nOrbital Crew",
                    precioDesde = 30.0, aforo = 800, entradasCompradas = 0, imagen = ""
                ),
                listOf(Triple("Early bird", 30.0, 200), Triple("General", 40.0, 600))
            )
            insertarConTramos(
                Evento(
                    nombre = "Sunset Sessions",
                    descripcion = "House al atardecer en la terraza.",
                    fecha = "2027-01-10", horaInicio = "18:00", horaFin = "23:00",
                    lugar = "Terraza Mar", lineUp = "Marea\nDJ Coral",
                    precioDesde = 12.5, aforo = 150, entradasCompradas = 0, imagen = ""
                ),
                listOf(Triple("Early bird", 12.5, 50), Triple("General", 16.0, 100))
            )
        }
    }
}
