package com.example.aftrevents.ui.rrpp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aftrevents.data.local.Evento
import com.example.aftrevents.data.repository.EventoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

// ViewModel de la pestaña RRPP: solo necesita la lista de eventos
class RrppViewModel(repo: EventoRepository) : ViewModel() {

    val eventos: StateFlow<List<Evento>> =
        repo.eventos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    companion object {
        fun factory(repo: EventoRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = RrppViewModel(repo) as T
        }
    }
}
