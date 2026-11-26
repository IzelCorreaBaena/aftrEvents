package com.example.aftrevents.data.repository

import kotlinx.coroutines.flow.Flow
import com.example.aftrevents.data.local.Evento
import com.example.aftrevents.data.local.EventoDao

class EventoRepository (private val eventoDao: EventoDao) {
    val eventos: Flow<List<Evento>> = eventoDao.obtenerTodos()

    fun evento(id: Long): Flow<Evento?> = eventoDao.obtenerPorId(id)

    val conEntradas: Flow<List<Evento>> = eventoDao.obtenerConEntradas()

    suspend fun guardar(evento: Evento) {
        if (evento.id == 0L) eventoDao.insertar(evento) else eventoDao.actualizar(evento)
    }
    suspend fun actualizar(evento: Evento) = eventoDao.actualizar(evento)
    suspend fun eliminar(evento: Evento) = eventoDao.eliminar(evento)

    suspend fun comprarEntrada(evento: Evento) {
        if (!evento.estaAgotado()) eventoDao.actualizar(evento.conEntradaComprada())
    }

    suspend fun cargarEjemplosSiVacia() {
        if (eventoDao.contar() == 0) {
            eventoDao.insertar(
                Evento(
                    nombre = "Afterdark · Xmas Edition",
                    descripcion = "Fiesta de Navidad hasta el amanecer.",
                    fecha = "2026-12-19", horaInicio = "23:00", horaFin = "06:00",
                    lugar = "Sala Apolo", lineUp = "DJ Nova\nKairo\nLuna B2B Sol",
                    precioDesde = 15.0, aforo = 300, entradasCompradas = 0, imagen = "",
                    destacado = true
                )
            )
            eventoDao.insertar(
                Evento(
                    nombre = "Neon Nights",
                    descripcion = "Techno y luces en la nave industrial.",
                    fecha = "2026-12-31", horaInicio = "00:00", horaFin = "08:00",
                    lugar = "Nave 9", lineUp = "Vega\nOrbital Crew",
                    precioDesde = 30.0, aforo = 800, entradasCompradas = 0, imagen = ""
                )
            )
            eventoDao.insertar(
                Evento(
                    nombre = "Sunset Sessions",
                    descripcion = "House al atardecer en la terraza.",
                    fecha = "2027-01-10", horaInicio = "18:00", horaFin = "23:00",
                    lugar = "Terraza Mar", lineUp = "Marea\nDJ Coral",
                    precioDesde = 12.5, aforo = 150, entradasCompradas = 0, imagen = ""
                )
            )
        }
    }

}
