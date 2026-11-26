package com.example.aftrevents.data.repository

import com.example.aftrevents.data.local.Rrpp
import com.example.aftrevents.data.local.RrppDao
import kotlinx.coroutines.flow.Flow

class RrppRepository(private val rrppDao: RrppDao) {

    fun deEvento(eventoId: Long): Flow<List<Rrpp>> = rrppDao.obtenerPorEvento(eventoId)

    fun rrpp(id: Long): Flow<Rrpp?> = rrppDao.obtenerPorId(id)

    suspend fun darDeAlta(rrpp: Rrpp): Boolean {
        val email = Rrpp.normalizarEmail(rrpp.email)
        if (rrppDao.obtenerPorEmail(email) != null) return false
        rrppDao.insertar(rrpp.copy(email = email, telefono = Rrpp.normalizarTelefono(rrpp.telefono)))
        return true
    }

    suspend fun identificar(email: String, telefono: String): Rrpp? =
        rrppDao.buscarPorEmailYTelefono(
            Rrpp.normalizarEmail(email),
            Rrpp.normalizarTelefono(telefono)
        )

    suspend fun cambiarActivo(rrpp: Rrpp) = rrppDao.actualizar(rrpp.alternarActivo())

    suspend fun sumarVenta(rrpp: Rrpp) = rrppDao.actualizar(rrpp.conVentaSumada())

    suspend fun eliminar(rrpp: Rrpp) = rrppDao.eliminar(rrpp)
}