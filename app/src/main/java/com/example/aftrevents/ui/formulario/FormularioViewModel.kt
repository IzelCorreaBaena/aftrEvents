package com.example.aftrevents.ui.formulario

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aftrevents.data.local.Evento
import com.example.aftrevents.data.repository.EventoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FormularioViewModel (
    private val repo: EventoRepository,
    private val eventoId: Long?) : ViewModel() {

    private val uiState = MutableStateFlow(FormularioUiState())
    val ui: StateFlow<FormularioUiState> = uiState.asStateFlow()

    private var entradasCompradas = 0       // para no perderlas al editar
    private var guardando = false           // evita guardar dos veces si se pulsa rápido

    init {
        if (eventoId != null) {
            viewModelScope.launch {
                val e = repo.evento(eventoId).first() ?: return@launch
                entradasCompradas = e.entradasCompradas
                uiState.value = FormularioUiState(
                    nombre = e.nombre,
                    descripcion = e.descripcion,
                    fecha = e.fecha,
                    horaInicio = e.horaInicio,
                    horaFin = e.horaFin,
                    lugar = e.lugar,
                    lineUp = e.lineUp,
                    aforo = e.aforo.toString(),
                    precio = e.precioDesde.toString(),
                    soloMayores18 = e.soloMayores18,
                    destacado = e.destacado
                )
            }
        }
    }

    fun onNombreChange(nombre: String) =
        uiState.update { it.copy(nombre = nombre, errorNombre = false) }

    fun onDescripcionChange(descripcion: String) =
        uiState.update { it.copy(descripcion = descripcion) }
    fun onFechaChange(v: String) = uiState.update { it.copy(fecha = v) }
    fun onHoraInicioChange(v: String) = uiState.update { it.copy(horaInicio = v) }
    fun onHoraFinChange(v: String) = uiState.update { it.copy(horaFin = v) }
    fun onLugarChange(v: String) = uiState.update { it.copy(lugar = v) }
    fun onLineUpChange(v: String) = uiState.update { it.copy(lineUp = v) }
    fun onPrecioChange(v: String) = uiState.update { it.copy(precio = v, errorPrecio = false) }
    fun onAforoChange(v: String) = uiState.update { it.copy(aforo = v, errorAforo = false) }
    fun onMayores18Change(v: Boolean) = uiState.update { it.copy(soloMayores18 = v) }
    fun onDestacadoChange(v: Boolean) = uiState.update { it.copy(destacado = v) }


    fun guardar(alTerminar: () -> Unit) {
        if (guardando) return
        val s = uiState.value
        val precio = s.precio.replace(",", ".").toDoubleOrNull()
        val aforo = s.aforo.toIntOrNull()
        val errorNombre = s.nombre.isBlank()

        if (errorNombre || precio == null || aforo == null) {
            uiState.update {
                it.copy(
                    errorNombre = errorNombre,
                    errorPrecio = precio == null,
                    errorAforo = aforo == null
                )
            }
            return
        }
        guardando = true
        viewModelScope.launch {
            repo.guardar(
                Evento(
                    id = eventoId ?: 0,
                    nombre = s.nombre.trim(),
                    precioDesde = precio,
                    aforo = aforo,
                    entradasCompradas = entradasCompradas,
                    descripcion = s.descripcion.trim(),
                    fecha = s.fecha.trim(),
                    horaInicio = s.horaInicio.trim(),
                    horaFin = s.horaFin.trim(),
                    lugar = s.lugar.trim(),
                    lineUp = s.lineUp,
                    imagen = "",
                    soloMayores18 = s.soloMayores18,
                    destacado = s.destacado
                )
            )
            alTerminar()
        }
    }

    companion object {
        fun factory(repo: EventoRepository, eventoId: Long?) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return FormularioViewModel(repo, eventoId) as T
            }
        }
    }
}
