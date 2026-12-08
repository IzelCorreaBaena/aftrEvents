package com.example.aftrevents.ui.formulario

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aftrevents.data.local.Evento
import com.example.aftrevents.data.local.Tramo
import com.example.aftrevents.data.repository.EventoRepository
import com.example.aftrevents.data.repository.TramoRepository
import com.example.aftrevents.data.storage.ImagenStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FormularioViewModel (
    private val repo: EventoRepository,
    private val tramoRepo: TramoRepository,
    private val imagenStorage: ImagenStorage,
    private val eventoId: Long?) : ViewModel() {

    private val uiState = MutableStateFlow(FormularioUiState(cargando = eventoId != null))
    val ui: StateFlow<FormularioUiState> = uiState.asStateFlow()

    private var entradasCompradas = 0       // para no perderlas al editar
    private var imagenOriginal = ""         // cartel guardado al abrir; se borra si se reemplaza
    private var guardando = false           // evita guardar dos veces si se pulsa rápido
    private var idCreado: Long? = null      // evento nuevo ya insertado (un reintento no lo duplica)

    init {
        if (eventoId != null) {
            viewModelScope.launch {
                tramoRepo.deEvento(eventoId).collect { t -> uiState.update { it.copy(tieneTramos = t.isNotEmpty()) } }
            }
        }
        if (eventoId != null) {
            viewModelScope.launch {
                val e = repo.evento(eventoId).first()
                if (e == null) {
                    // El evento ya no existe: no hay nada que editar
                    uiState.update { it.copy(cargando = false, guardado = true) }
                    return@launch
                }
                entradasCompradas = e.entradasCompradas
                imagenOriginal = e.imagen
                uiState.update { FormularioUiState(tieneTramos = it.tieneTramos,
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
                    destacado = e.destacado,
                    imagen = e.imagen,
                    entradasVendidas = e.entradasCompradas,
                    cargando = false
                ) }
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
    fun onAforoChange(v: String) = uiState.update { it.copy(aforo = v, errorAforo = false, errorAforoBajo = false) }
    fun onMayores18Change(v: Boolean) = uiState.update { it.copy(soloMayores18 = v) }
    fun onDestacadoChange(v: Boolean) = uiState.update { it.copy(destacado = v) }

    // null = el usuario cerró el selector sin elegir nada
    fun onCartelElegido(uri: Uri?) {
        if (uri != null) uiState.update { it.copy(imagenNueva = uri, errorImagen = false) }
    }

    fun onQuitarCartel() =
        uiState.update { it.copy(imagen = "", imagenNueva = null, errorImagen = false) }

    /** Guarda el evento. Al terminar con éxito, el estado pasa a guardado = true. */
    fun guardar() {
        if (guardando || uiState.value.cargando) return
        val s = uiState.value
        val precio = s.precio.replace(",", ".").toDoubleOrNull()
        val aforo = s.aforo.toIntOrNull()
        val errorNombre = s.nombre.isBlank()

        // Con tramos, precio y aforo no se editan aquí: se conservan los del evento
        val errorPrecio = !s.tieneTramos && (precio == null || !precio.isFinite() || precio < 0)
        val errorAforo = !s.tieneTramos && (aforo == null || aforo < 1)
        val errorAforoBajo = !s.tieneTramos && !errorAforo && aforo != null && aforo < entradasCompradas
        if (errorNombre || errorPrecio || errorAforo || errorAforoBajo) {
            uiState.update {
                it.copy(
                    errorNombre = errorNombre,
                    errorPrecio = errorPrecio,
                    errorAforo = errorAforo,
                    errorAforoBajo = errorAforoBajo
                )
            }
            return
        }
        guardando = true
        uiState.update { it.copy(errorImagen = false, errorTramo = false) }
        viewModelScope.launch {
            var rutaNueva: String? = null
            try {
                val imagen = if (s.imagenNueva != null) {
                    imagenStorage.copiarCartel(s.imagenNueva).also { rutaNueva = it }
                } else s.imagen

                val evento = Evento(
                    id = eventoId ?: idCreado ?: 0,
                    nombre = s.nombre.trim(),
                    precioDesde = precio ?: 0.0,
                    aforo = aforo ?: 0,
                    entradasCompradas = entradasCompradas,
                    descripcion = s.descripcion.trim(),
                    fecha = s.fecha.trim(),
                    horaInicio = s.horaInicio.trim(),
                    horaFin = s.horaFin.trim(),
                    lugar = s.lugar.trim(),
                    lineUp = s.lineUp,
                    imagen = imagen,
                    soloMayores18 = s.soloMayores18,
                    destacado = s.destacado
                )
                val id = repo.guardar(evento)
                if (eventoId == null) idCreado = id
                rutaNueva = null    // ya está en BD: no se debe borrar si falla algo después

                // Ya guardado: el cartel anterior queda huérfano y se borra
                if (imagenOriginal.isNotBlank() && imagenOriginal != imagen) {
                    imagenStorage.borrar(imagenOriginal)
                }
                imagenOriginal = imagen

                if (!asegurarTramoPorDefecto(id, evento)) {
                    // El evento está guardado pero sin tramo de venta: se avisa y se puede reintentar
                    uiState.update { it.copy(errorTramo = true) }
                    guardando = false
                    return@launch
                }
                uiState.update { it.copy(guardado = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // La copia o el guardado fallaron: se avisa y se puede reintentar
                rutaNueva?.let { imagenStorage.borrar(it) }
                uiState.update { it.copy(errorImagen = true) }
                guardando = false
            }
        }
    }

    // Si el evento no tiene tramos, crea uno con el precio y las entradas aún disponibles.
    // Devuelve false si falló la creación.
    private suspend fun asegurarTramoPorDefecto(id: Long, evento: Evento): Boolean {
        if (tramoRepo.deEvento(id).first().isNotEmpty()) return true
        val cantidad = evento.aforo - entradasCompradas
        // Sin plazas libres (evento ya agotado) no hay tramo que crear
        if (cantidad < 1) return true
        return tramoRepo.crear(
            Tramo(
                eventoId = id,
                nombre = "General",
                precio = evento.precioDesde,
                cantidad = cantidad
            )
        ).isSuccess
    }

    companion object {
        fun factory(
            repo: EventoRepository,
            tramoRepo: TramoRepository,
            imagenStorage: ImagenStorage,
            eventoId: Long?
        ) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return FormularioViewModel(repo, tramoRepo, imagenStorage, eventoId) as T
            }
        }
    }
}
