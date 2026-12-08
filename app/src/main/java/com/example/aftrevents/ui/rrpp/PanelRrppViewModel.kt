package com.example.aftrevents.ui.rrpp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aftrevents.data.local.EstadoEntrada
import com.example.aftrevents.data.local.Evento
import com.example.aftrevents.data.local.Rrpp
import com.example.aftrevents.data.repository.EntradaRepository
import com.example.aftrevents.data.repository.EventoRepository
import com.example.aftrevents.data.repository.RrppRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

sealed interface PanelRrppUiState {
    data object Cargando : PanelRrppUiState
    data object RrppNoExiste : PanelRrppUiState
    data class Datos(
        val rrpp: Rrpp,
        val evento: Evento?,
        val validadas: Int,
        val totalEntradas: Int
    ) : PanelRrppUiState {
        // Solo un RRPP activo y con evento existente puede escanear
        val puedeEscanear: Boolean get() = rrpp.activo && evento != null
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class PanelRrppViewModel(
    rrppRepo: RrppRepository,
    eventoRepo: EventoRepository,
    entradaRepo: EntradaRepository,
    rrppId: Long
) : ViewModel() {

    val ui: StateFlow<PanelRrppUiState> =
        rrppRepo.rrpp(rrppId)
            .flatMapLatest { rrpp -> datos(rrpp, eventoRepo, entradaRepo) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PanelRrppUiState.Cargando)

    private fun datos(
        rrpp: Rrpp?,
        eventoRepo: EventoRepository,
        entradaRepo: EntradaRepository
    ): Flow<PanelRrppUiState> {
        if (rrpp == null) return flowOf(PanelRrppUiState.RrppNoExiste)
        return combine(
            eventoRepo.evento(rrpp.eventoId),
            entradaRepo.entradasDeEvento(rrpp.eventoId)
        ) { evento, entradas ->
            PanelRrppUiState.Datos(
                rrpp = rrpp,
                evento = evento,
                validadas = entradas.count { it.estado == EstadoEntrada.USADA },
                totalEntradas = entradas.size
            )
        }
    }

    companion object {
        fun factory(
            rrppRepo: RrppRepository,
            eventoRepo: EventoRepository,
            entradaRepo: EntradaRepository,
            rrppId: Long
        ) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                PanelRrppViewModel(rrppRepo, eventoRepo, entradaRepo, rrppId) as T
        }
    }
}
