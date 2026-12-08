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
    val error: Boolean = false,
    val entrando: Boolean = false,      // identificando: evita dobles pulsaciones
    val rrppId: Long? = null            // acceso concedido: la pantalla navega y lo consume
)

class AccesoRrppViewModel(private val repo: RrppRepository) : ViewModel() {

    private val uiState = MutableStateFlow(AccesoRrppUiState())
    val ui: StateFlow<AccesoRrppUiState> = uiState.asStateFlow()

    fun onEmailChange(v: String) = uiState.update { it.copy(email = v, error = false) }
    fun onTelefonoChange(v: String) = uiState.update { it.copy(telefono = v, error = false) }

    fun acceder() {
        val s = uiState.value
        if (s.entrando || s.rrppId != null) return

        if (s.email.isBlank() || s.telefono.isBlank()) {
            uiState.update { it.copy(error = true) }
            return
        }

        uiState.update { it.copy(entrando = true) }
        viewModelScope.launch {
            val rrpp = try {
                repo.identificar(s.email, s.telefono)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (rrpp == null) {
                uiState.update { it.copy(error = true, entrando = false) }
            } else {
                // entrando queda en true hasta salir de la pantalla
                uiState.update { it.copy(rrppId = rrpp.id) }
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