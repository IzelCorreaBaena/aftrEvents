package com.example.aftrevents.ui.rrpp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aftrevents.data.local.Rrpp
import com.example.aftrevents.data.repository.RrppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AltaRrppUiState(
    val nombre: String = "",
    val apellido: String = "",
    val email: String = "",
    val telefono: String = "",
    val comision: String = "",
    val errorCampos: Boolean = false,
    val errorEmail: Boolean = false,
    val errorEmailDuplicado: Boolean = false,
    val errorComision: Boolean = false
)

class RrppEventoViewModel (
    private val repo: RrppRepository,
    private val eventoId: Long) : ViewModel() {

    val rrpp: StateFlow<List<Rrpp>> =
        repo.deEvento(eventoId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val uiState = MutableStateFlow(AltaRrppUiState())
    val alta: StateFlow<AltaRrppUiState> = uiState.asStateFlow()

    fun onNombreChange(v: String) = uiState.update { it.copy(nombre = v, errorCampos = false) }
    fun onApellidoChange(v: String) = uiState.update { it.copy(apellido = v, errorCampos = false) }
    fun onEmailChange(v: String) = uiState.update { it.copy(email = v, errorEmail = false, errorEmailDuplicado = false) }
    fun onTelefonoChange(v: String) = uiState.update { it.copy(telefono = v, errorCampos = false) }
    fun onComisionChange(v: String) = uiState.update { it.copy(comision = v, errorComision = false) }

    fun anadir() {
        val s = uiState.value
        val comision = s.comision.replace(",", ".").toDoubleOrNull()
        val faltancampos =
            listOf(s.nombre, s.apellido, s.email, s.telefono, s.comision).any { it.isBlank() }
        val emailValido = android.util.Patterns.EMAIL_ADDRESS.matcher(s.email.trim()).matches()

        if (faltancampos || comision == null || !emailValido) {
            uiState.update {
                it.copy(
                    errorCampos = faltancampos,
                    errorComision = comision == null,
                    errorEmail = !emailValido
                )
            }
            return
        }
        viewModelScope.launch {
            val estaBien = repo.darDeAlta(
                Rrpp(
                    eventoId = eventoId,
                    nombre = s.nombre.trim(),
                    apellido = s.apellido.trim(),
                    email = s.email.trim(),
                    telefono = s.telefono.trim(),
                    comision = comision
                )
            )
            if (!estaBien) uiState.update { it.copy(errorEmailDuplicado = true) }
            else uiState.update { AltaRrppUiState() }
        }

    }
    fun cambiarActivo(rrpp: Rrpp) {
        viewModelScope.launch { repo.cambiarActivo(rrpp) }
    }

    fun sumarVenta(rrpp: Rrpp) {
        viewModelScope.launch { repo.sumarVenta(rrpp) }
    }

    companion object {
        fun factory(repo: RrppRepository, eventoId: Long) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                RrppEventoViewModel(repo, eventoId) as T
        }
    }
}

