package com.example.aftrevents.ui.rrpp.escaner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aftrevents.data.local.TramoDao
import com.example.aftrevents.data.repository.EntradaRepository
import com.example.aftrevents.domain.ResultadoValidacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EscanerUiState(
    val procesando: Boolean = false,
    val resultado: ResultadoValidacion? = null,
    val error: Boolean = false,
    val codigoManual: String = ""
) {
    /** El análisis de la cámara solo corre si no hay validación ni resultado en pantalla. */
    val escaneando: Boolean get() = !procesando && resultado == null
}

class EscanerViewModel(
    private val entradaRepo: EntradaRepository,
    private val tramoDao: TramoDao,
    private val eventoId: Long,
    private val rrppId: Long,
    private val reloj: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val uiState = MutableStateFlow(EscanerUiState())
    val ui: StateFlow<EscanerUiState> = uiState.asStateFlow()

    private var ultimoCodigo: String? = null
    private var ultimoInstante = 0L

    fun onCodigoManualChange(v: String) = uiState.update { it.copy(codigoManual = v) }

    fun validarManual() {
        val codigo = uiState.value.codigoManual.trim()
        if (codigo.isNotEmpty()) onCodigoDetectado(codigo, manual = true)
    }

    /** Punto de entrada único (cámara o manual). Solo una validación a la vez. */
    fun onCodigoDetectado(codigo: String, manual: Boolean = false) {
        val limpio = codigo.trim()
        if (limpio.isEmpty()) return
        val ahora = reloj()
        // Un único escaneo dispara una sola validación (comprobación + marca síncronas en hilo main)
        val s = uiState.value
        if (!s.escaneando) return
        if (!manual && limpio == ultimoCodigo && ahora - ultimoInstante < PAUSA_MISMO_CODIGO_MS) return
        uiState.update { it.copy(procesando = true, error = false) }
        ultimoCodigo = limpio
        ultimoInstante = ahora

        viewModelScope.launch {
            try {
                val r = entradaRepo.validar(limpio, eventoId, rrppId)
                val enriquecido = if (r is ResultadoValidacion.Valida && r.tramoNombre.isEmpty()) {
                    r.copy(tramoNombre = tramoDao.obtenerPorId(r.entrada.tramoId)?.nombre.orEmpty())
                } else {
                    r
                }
                uiState.update { it.copy(procesando = false, resultado = enriquecido, codigoManual = "") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                uiState.update { it.copy(procesando = false, error = true) }
            }
        }
    }

    /** Cierra el resultado y reanuda el escaneo. */
    fun siguiente() {
        ultimoInstante = reloj()
        uiState.update { it.copy(resultado = null, error = false) }
    }

    companion object {
        private const val PAUSA_MISMO_CODIGO_MS = 3_000L

        fun factory(
            entradaRepo: EntradaRepository,
            tramoDao: TramoDao,
            eventoId: Long,
            rrppId: Long
        ) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                EscanerViewModel(entradaRepo, tramoDao, eventoId, rrppId) as T
        }
    }
}
