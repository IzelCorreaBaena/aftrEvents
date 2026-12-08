package com.example.aftrevents.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.example.aftrevents.data.local.Rrpp
import com.example.aftrevents.data.local.RrppDao
import kotlinx.coroutines.flow.Flow

class RrppRepository(private val rrppDao: RrppDao) {

    fun deEvento(eventoId: Long): Flow<List<Rrpp>> = rrppDao.obtenerPorEvento(eventoId)

    fun rrpp(id: Long): Flow<Rrpp?> = rrppDao.obtenerPorId(id)

    /** false si el teléfono no es válido, el email ya existe o la BD rechaza la fila. */
    suspend fun darDeAlta(rrpp: Rrpp): Boolean {
        val email = Rrpp.normalizarEmail(rrpp.email)
        if (!Rrpp.esTelefonoValido(rrpp.telefono)) return false
        if (rrppDao.obtenerPorEmail(email) != null) return false
        return try {
            rrppDao.insertar(rrpp.copy(email = email, telefono = Rrpp.normalizarTelefono(rrpp.telefono)))
            true
        } catch (e: SQLiteConstraintException) {
            false
        }
    }

    suspend fun identificar(email: String, telefono: String): Rrpp? {
        val tel = Rrpp.normalizarTelefono(telefono)
        if (!Rrpp.esTelefonoValido(tel)) return null
        return rrppDao.buscarPorEmailYTelefono(Rrpp.normalizarEmail(email), tel)
    }

    // UPDATE parciales: un Rrpp obsoleto de la UI no pisa entradasVendidas (lost update).
    suspend fun cambiarActivo(rrpp: Rrpp) {
        rrppDao.fijarActivo(rrpp.id, !rrpp.activo)
    }

    suspend fun eliminar(rrpp: Rrpp) = rrppDao.eliminar(rrpp)
}
