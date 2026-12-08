package com.example.aftrevents.ui.compra

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.aftrevents.data.local.Tramo
import com.example.aftrevents.data.repository.CompraRepository
import com.example.aftrevents.data.repository.EventoRepository
import com.example.aftrevents.data.repository.TramoRepository
import com.example.aftrevents.domain.CampoAsistente
import com.example.aftrevents.domain.MAX_ENTRADAS_POR_COMPRA
import com.example.aftrevents.domain.ResultadoCompra
import com.example.aftrevents.domain.indicesDocumentoRepetido
import com.example.aftrevents.domain.validarAsistentes
import com.example.aftrevents.domain.validarCantidad
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CompraViewModel(
    private val compraRepo: CompraRepository,
    tramoRepo: TramoRepository,
    eventoRepo: EventoRepository,
    private val eventoId: Long
) : ViewModel() {

    private val _estado = MutableStateFlow(CompraUiState())
    val estado: StateFlow<CompraUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            eventoRepo.evento(eventoId).collect { e ->
                _estado.update { it.copy(nombreEvento = e?.nombre.orEmpty()) }
            }
        }
        viewModelScope.launch {
            tramoRepo.deEvento(eventoId).collect { lista ->
                val activo = lista.sortedBy { it.orden }.firstOrNull { !it.agotado() }
                _estado.update {
                    val cambio = it.tramo != null && it.tramo.id != activo?.id
                    recalcular(
                        it.copy(
                            cargando = false,
                            tramo = activo,
                            error = if (cambio) null else it.error,
                            avisoTramoCambiado = if (cambio) true else it.avisoTramoCambiado
                        )
                    )
                }
            }
        }
    }

    fun cambiarCantidad(nueva: Int) {
        _estado.update { actual ->
            val n = nueva.coerceIn(1, actual.maximo)
            if (n == actual.cantidad && n == actual.asistentes.size) return@update actual
            recalcular(actual.copy(cantidad = n, error = null, avisoTramoCambiado = false))
        }
    }

    fun editar(indice: Int, campo: CampoAsistente, valor: String) {
        _estado.update { actual ->
            if (indice !in actual.asistentes.indices) return@update actual
            val a = actual.asistentes[indice]
            val nuevo = when (campo) {
                CampoAsistente.NOMBRE -> a.copy(nombre = valor)
                CampoAsistente.APELLIDOS -> a.copy(apellidos = valor)
                CampoAsistente.DOCUMENTO -> a.copy(documento = valor)
                CampoAsistente.EMAIL -> a.copy(email = valor)
            }
            recalcular(
                actual.copy(
                    asistentes = actual.asistentes.toMutableList().also { it[indice] = nuevo },
                    tocados = actual.tocados + (indice to campo),
                    error = null,
                    avisoTramoCambiado = false
                )
            )
        }
    }

    /** Ajusta el nº de formularios a la cantidad y recalcula los campos inválidos. */
    private fun recalcular(s: CompraUiState): CompraUiState {
        val n = s.cantidad.coerceIn(1, s.maximo)
        val lista = List(n) { s.asistentes.getOrElse(it) { AsistenteForm() } }
        val invalidos = validarAsistentes(lista.map { it.aDatos() })
            .map { it.indice to it.campo }.toSet()
        val repetidos = indicesDocumentoRepetido(lista.map { it.aDatos() })
        return s.copy(
            repetidos = repetidos,
            cantidad = n,
            asistentes = lista,
            tocados = s.tocados.filter { it.first < n }.toSet(),
            invalidos = invalidos
        )
    }

    fun confirmar() {
        val actual = _estado.value
        if (actual.procesando) return
        val tramo: Tramo = actual.tramo ?: run {
            _estado.update { it.copy(error = ErrorCompra.TramoAgotado) }
            return
        }

        // Defensa en el ViewModel: la UI no es la barrera
        if (!validarCantidad(actual.cantidad).esValida ||
            actual.cantidad > MAX_ENTRADAS_POR_COMPRA
        ) {
            _estado.update { it.copy(error = ErrorCompra.Cantidad) }
            return
        }
        val datos = actual.asistentes.map { it.aDatos() }
        val errores = validarAsistentes(datos)
        if (datos.size != actual.cantidad || errores.isNotEmpty()) {
            // Muestra todos los errores, no solo los de campos tocados
            _estado.update {
                it.copy(
                    error = ErrorCompra.Datos,
                    tocados = errores.map { e -> e.indice to e.campo }.toSet() + it.tocados
                )
            }
            return
        }

        _estado.update { it.copy(procesando = true, error = null, avisoTramoCambiado = false) }
        viewModelScope.launch {
            val resultado = try {
                compraRepo.comprar(eventoId, tramo.id, datos)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            when (resultado) {
                is ResultadoCompra.Exito -> {
                    // procesando queda en true: evita un segundo envío mientras se navega
                    _estado.update { it.copy(compraCompletada = true) }
                }
                else -> _estado.update {
                    it.copy(procesando = false, error = resultado.aError())
                }
            }
        }
    }

    private fun ResultadoCompra?.aError(): ErrorCompra = when (this) {
        null -> ErrorCompra.Desconocido
        is ResultadoCompra.Exito -> ErrorCompra.Desconocido
        ResultadoCompra.CantidadInvalida -> ErrorCompra.Cantidad
        is ResultadoCompra.SinStock -> ErrorCompra.SinStock(restantes)
        ResultadoCompra.TramoAgotado -> ErrorCompra.TramoAgotado
        is ResultadoCompra.DatosInvalidos -> ErrorCompra.Datos
        ResultadoCompra.EventoInexistente -> ErrorCompra.EventoInexistente
    }

    companion object {
        fun factory(
            compraRepo: CompraRepository,
            tramoRepo: TramoRepository,
            eventoRepo: EventoRepository,
            eventoId: Long
        ) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                CompraViewModel(compraRepo, tramoRepo, eventoRepo, eventoId) as T
        }
    }
}
