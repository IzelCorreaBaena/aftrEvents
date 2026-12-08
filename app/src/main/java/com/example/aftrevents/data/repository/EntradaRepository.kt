package com.example.aftrevents.data.repository

import com.example.aftrevents.data.local.EntradaConEvento
import com.example.aftrevents.data.local.Entrada
import com.example.aftrevents.data.local.EntradaDao
import com.example.aftrevents.data.local.EstadoEntrada
import com.example.aftrevents.data.local.RrppDao
import com.example.aftrevents.domain.ResultadoValidacion
import kotlinx.coroutines.flow.Flow

class EntradaRepository(
    private val entradaDao: EntradaDao,
    private val rrppDao: RrppDao,
    private val reloj: () -> Long = System::currentTimeMillis
) {
    fun misEntradas(): Flow<List<EntradaConEvento>> = entradaDao.misEntradas()

    fun entradasDeEvento(eventoId: Long): Flow<List<Entrada>> = entradaDao.deEvento(eventoId)

    /**
     * Valida (consume) una entrada con un único UPDATE condicional que incluye la comprobación
     * de que el RRPP existe, está activo y pertenece al evento (sin ventana entre check y update).
     */
    suspend fun validar(codigo: String, eventoId: Long, rrppId: Long): ResultadoValidacion {
        val limpio = codigo.trim()
        val afectadas = entradaDao.marcarUsada(limpio, eventoId, rrppId, reloj())
        if (afectadas == 1) {
            val entrada = entradaDao.obtenerPorCodigo(limpio) ?: return ResultadoValidacion.NoExiste
            return ResultadoValidacion.Valida(entrada)
        }
        // No se consumió: averiguar el motivo (solo informativo, ya no afecta a la seguridad)
        val rrpp = rrppDao.obtenerSuspend(rrppId)
        if (rrpp == null || !rrpp.activo || rrpp.eventoId != eventoId) return ResultadoValidacion.NoAutorizado
        val entrada = entradaDao.obtenerPorCodigo(limpio) ?: return ResultadoValidacion.NoExiste
        return when {
            entrada.eventoId != eventoId -> ResultadoValidacion.OtroEvento
            entrada.estado == EstadoEntrada.USADA ->
                ResultadoValidacion.YaUsada(entrada.fechaValidacion ?: 0L)
            else -> ResultadoValidacion.NoExiste // inalcanzable salvo carrera: no se consumió
        }
    }
}
