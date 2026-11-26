package com.example.aftrevents.ui.detalle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aftrevents.data.local.Evento
import com.example.aftrevents.data.repository.EventoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DetalleViewModel(
    private val repo: EventoRepository,
    eventoId: Long
) : ViewModel() {

    val evento: StateFlow<Evento?> = repo.evento(eventoId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun comprar() {
        val actual = evento.value ?: return
        viewModelScope.launch { repo.comprarEntrada(actual) }
    }

    fun borrar(alTerminar: () -> Unit) {
        val actual = evento.value ?: return
        viewModelScope.launch { repo.eliminar(actual)
        alTerminar()
     }
    }

    companion object {
        fun factory(repo: EventoRepository, eventoId: Long) = object :
            ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                DetalleViewModel(repo, eventoId) as T
        }

    }
}