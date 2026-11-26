package com.example.aftrevents.ui.rrpp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aftrevents.data.repository.RrppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccesoRrppUiState(
    val email: String = "",
    val telefono: String = "",
    val error: Boolean = false
)

class AccesoRrppViewModel(private val repo: RrppRepository) : ViewModel() {

    private val uiState = MutableStateFlow(AccesoRrppUiState())
    val ui: StateFlow<AccesoRrppUiState> = uiState.asStateFlow()

    fun onEmailChange(v: String) = uiState.update { it.copy(email = v, error = false) }
    fun onTelefonoChange(v: String) = uiState.update { it.copy(telefono = v, error = false) }

    fun acceder(alEntrar: (Long) -> Unit) {
        val s = uiState.value

        if (s.email.isBlank() || s.telefono.isBlank()) {
            uiState.update { it.copy(error = true) }
            return
        }

        viewModelScope.launch {
            val rrpp = repo.identificar(s.email, s.telefono)
            if (rrpp == null) {
                uiState.update { it.copy(error = true) }
            } else {
                alEntrar(rrpp.id)
            }
        }
    }

    companion object {
        fun factory(repo: RrppRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AccesoRrppViewModel(repo) as T
        }
    }
}