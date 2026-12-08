package com.example.aftrevents.ui.rrpp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aftrevents.data.local.Rrpp
import com.example.aftrevents.data.repository.RrppRepository
import com.example.aftrevents.domain.esEmailValido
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
    val errorComision: Boolean = false,
    val errorTelefono: Boolean = false,
    val guardando: Boolean = false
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
    fun onTelefonoChange(v: String) = uiState.update { it.copy(telefono = v, errorCampos = false, errorTelefono = false) }
    fun onComisionChange(v: String) = uiState.update { it.copy(comision = v, errorComision = false) }

    fun anadir() {
        val s = uiState.value
        if (s.guardando) return
        val comision = s.comision.replace(",", ".").toDoubleOrNull()
        val faltancampos =
            listOf(s.nombre, s.apellido, s.email, s.telefono, s.comision).any { it.isBlank() }
        val emailValido = esEmailValido(s.email)
        val telefonoValido = s.telefono.isBlank() || Rrpp.esTelefonoValido(s.telefono)

        if (faltancampos || comision == null || !emailValido || !telefonoValido) {
            uiState.update {
                it.copy(
                    errorCampos = faltancampos,
                    errorComision = comision == null,
                    errorEmail = !emailValido,
                    errorTelefono = !telefonoValido
                )
            }
            return
        }
        uiState.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val estaBien = try { repo.darDeAlta(
                Rrpp(
                    eventoId = eventoId,
                    nombre = s.nombre.trim(),
                    apellido = s.apellido.trim(),
                    email = s.email.trim(),
                    telefono = s.telefono.trim(),
                    comision = comision
                )
            ) } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            if (!estaBien) uiState.update { it.copy(errorEmailDuplicado = true, guardando = false) }
            else uiState.update { AltaRrppUiState() }
        }

    }
    fun cambiarActivo(rrpp: Rrpp) {
        viewModelScope.launch { repo.cambiarActivo(rrpp) }
    }

    fun eliminar(rrpp: Rrpp) {
        viewModelScope.launch { repo.eliminar(rrpp) }
    }

    companion object {
        fun factory(repo: RrppRepository, eventoId: Long) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                RrppEventoViewModel(repo, eventoId) as T
        }
    }
}

