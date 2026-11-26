package com.example.aftrevents.ui.cartelera

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aftrevents.data.local.Evento
import com.example.aftrevents.data.repository.EventoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CarteleraViewModel(private val repo: EventoRepository) : ViewModel() {

    val eventos: StateFlow<List<Evento>> =
        repo.eventos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch { repo.cargarEjemplosSiVacia() }
    }

    companion object {
        fun factory(repo: EventoRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                CarteleraViewModel(repo) as T
        }
    }
}