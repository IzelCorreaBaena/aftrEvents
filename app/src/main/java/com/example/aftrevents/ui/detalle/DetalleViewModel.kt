package com.example.aftrevents.ui.detalle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aftrevents.data.local.Evento
import com.example.aftrevents.data.local.Tramo
import com.example.aftrevents.data.repository.EventoRepository
import com.example.aftrevents.data.repository.TramoRepository
import com.example.aftrevents.data.storage.ImagenStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de acciones de la pantalla (borrado). */
data class DetalleAccionesState(
    val borrado: Boolean = false,          // el evento se borró: la pantalla debe salir
    val errorConEntradas: Boolean = false  // borrado bloqueado: hay entradas vendidas
)

class DetalleViewModel(
    private val repo: EventoRepository,
    tramoRepo: TramoRepository,
    private val imagenStorage: ImagenStorage,
    eventoId: Long
) : ViewModel() {

    val evento: StateFlow<Evento?> = repo.evento(eventoId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** true hasta que Room emite por primera vez (evita mostrar "no encontrado" mientras carga). */
    val cargando: StateFlow<Boolean> = repo.evento(eventoId).map { false }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    // Ordenados por "orden"; el tramo activo es el primero con stock
    val tramos: StateFlow<List<Tramo>> = tramoRepo.deEvento(eventoId)
        .map { lista -> lista.sortedBy { it.orden } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val acciones = MutableStateFlow(DetalleAccionesState())
    val estadoAcciones: StateFlow<DetalleAccionesState> = acciones.asStateFlow()

    fun borrar() {
        val actual = evento.value ?: return
        if (actual.entradasCompradas > 0) {
            acciones.update { it.copy(errorConEntradas = true) }
            return
        }
        viewModelScope.launch {
            if (repo.eliminar(actual)) {
                imagenStorage.borrar(actual.imagen)
                acciones.update { it.copy(borrado = true) }
            } else {
                acciones.update { it.copy(errorConEntradas = true) }
            }
        }
    }

    fun descartarError() = acciones.update { it.copy(errorConEntradas = false) }

    companion object {
        fun factory(
            repo: EventoRepository,
            tramoRepo: TramoRepository,
            imagenStorage: ImagenStorage,
            eventoId: Long
        ) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                DetalleViewModel(repo, tramoRepo, imagenStorage, eventoId) as T
        }
    }
}
