package com.example.aftrevents.ui.entradas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aftrevents.data.local.EntradaConEvento
import com.example.aftrevents.data.repository.EntradaRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class EntradasViewModel(repo: EntradaRepository) : ViewModel() {
    val entradas: StateFlow<List<EntradaConEvento>?> =  // null = cargando
        repo.misEntradas().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    companion object {
        fun factory(repo: EntradaRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                EntradasViewModel(repo) as T
        }
    }
}
