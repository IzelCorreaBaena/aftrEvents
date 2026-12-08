package com.example.aftrevents.ui.tramos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aftrevents.data.local.Tramo
import com.example.aftrevents.data.repository.TramoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ErrorCampoTramo { NOMBRE, PRECIO, CANTIDAD }

/** Eventos de un solo uso para la UI. */
sealed interface MensajeTramos {
    data object ErrorGuardar : MensajeTramos
    data class NoBorrable(val nombre: String) : MensajeTramos
}

data class TramoFormState(
    val nombre: String = "",
    val precio: String = "",
    val cantidad: String = "",
    val errores: Set<ErrorCampoTramo> = emptySet(),
    val guardando: Boolean = false
)

class TramosViewModel(
    private val repo: TramoRepository,
    private val eventoId: Long
) : ViewModel() {

    /** null mientras carga. */
    val tramos: StateFlow<List<Tramo>?> = repo.deEvento(eventoId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _form = MutableStateFlow(TramoFormState())
    val form: StateFlow<TramoFormState> = _form.asStateFlow()

    private val _mensaje = MutableStateFlow<MensajeTramos?>(null)
    val mensaje: StateFlow<MensajeTramos?> = _mensaje.asStateFlow()

    fun onNombre(v: String) = _form.update { it.copy(nombre = v, errores = it.errores - ErrorCampoTramo.NOMBRE) }
    fun onPrecio(v: String) = _form.update { it.copy(precio = v, errores = it.errores - ErrorCampoTramo.PRECIO) }
    fun onCantidad(v: String) = _form.update { it.copy(cantidad = v, errores = it.errores - ErrorCampoTramo.CANTIDAD) }
    fun descartarMensaje() { _mensaje.value = null }

    fun crear() {
        val f = _form.value
        if (f.guardando) return
        val precio = parsePrecio(f.precio)
        val cantidad = f.cantidad.trim().toIntOrNull()
        val errores = buildSet {
            if (f.nombre.isBlank()) add(ErrorCampoTramo.NOMBRE)
            if (precio == null) add(ErrorCampoTramo.PRECIO)
            if (cantidad == null || cantidad < 1) add(ErrorCampoTramo.CANTIDAD)
        }
        if (errores.isNotEmpty() || precio == null || cantidad == null) {
            _form.update { it.copy(errores = errores) }
            return
        }
        _form.update { it.copy(guardando = true, errores = emptySet()) }
        viewModelScope.launch {
            val r = repo.crear(
                Tramo(eventoId = eventoId, nombre = f.nombre.trim(), precio = precio, cantidad = cantidad, orden = 0)
            )
            if (r.isSuccess) {
                _form.value = TramoFormState()
            } else {
                _form.update { it.copy(guardando = false) }
                _mensaje.value = MensajeTramos.ErrorGuardar
            }
        }
    }

    fun borrar(tramo: Tramo) {
        viewModelScope.launch {
            if (!repo.eliminar(tramo)) _mensaje.value = MensajeTramos.NoBorrable(tramo.nombre)
        }
    }

    /** Acepta coma o punto decimal. Devuelve null si no es un número finito >= 0. */
    private fun parsePrecio(texto: String): Double? {
        val v = texto.trim().replace(',', '.').toDoubleOrNull() ?: return null
        return if (v.isFinite() && v >= 0.0) v else null
    }

    companion object {
        fun factory(repo: TramoRepository, eventoId: Long) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                TramosViewModel(repo, eventoId) as T
        }
    }
}
