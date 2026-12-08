package com.example.aftrevents.ui.compra

import com.example.aftrevents.data.local.Tramo
import com.example.aftrevents.domain.CampoAsistente
import com.example.aftrevents.domain.DatosAsistente
import com.example.aftrevents.domain.MAX_ENTRADAS_POR_COMPRA

/** Texto de los campos de un asistente (sin validar). */
data class AsistenteForm(
    val nombre: String = "",
    val apellidos: String = "",
    val documento: String = "",
    val email: String = ""
) {
    fun aDatos() = DatosAsistente(nombre.trim(), apellidos.trim(), documento.trim(), email.trim())
}

/** Qué mensaje de error mostrar arriba (los textos viven en strings_compra.xml). */
sealed interface ErrorCompra {
    data object Cantidad : ErrorCompra
    data class SinStock(val restantes: Int) : ErrorCompra
    data object TramoAgotado : ErrorCompra
    data object Datos : ErrorCompra
    data object EventoInexistente : ErrorCompra
    data object Desconocido : ErrorCompra
}

data class CompraUiState(
    val cargando: Boolean = true,
    val nombreEvento: String = "",
    /** Tramo activo (menor orden con stock) o null si no hay entradas a la venta. */
    val tramo: Tramo? = null,
    val cantidad: Int = 1,
    val asistentes: List<AsistenteForm> = listOf(AsistenteForm()),
    /** Campos ya editados por el usuario: solo a esos se les muestra el error. */
    val tocados: Set<Pair<Int, CampoAsistente>> = emptySet(),
    /** Campos inválidos ahora mismo (se calculan con ReglasCompra). */
    val invalidos: Set<Pair<Int, CampoAsistente>> = emptySet(),
    /** Índices de asistentes cuyo documento está repetido en la misma compra. */
    val repetidos: Set<Int> = emptySet(),
    val procesando: Boolean = false,
    /** La compra terminó con éxito: la pantalla debe navegar (se consume con compraConsumida). */
    val compraCompletada: Boolean = false,
    /** El tramo activo cambió mientras el usuario rellenaba el formulario. */
    val avisoTramoCambiado: Boolean = false,
    val error: ErrorCompra? = null
) {
    /** Tope del stepper: 1..10 y no más que las restantes del tramo activo. */
    val maximo: Int
        get() = minOf(MAX_ENTRADAS_POR_COMPRA, tramo?.restantes() ?: 0).coerceAtLeast(1)

    val total: Double get() = (tramo?.precio ?: 0.0) * cantidad

    val puedeConfirmar: Boolean
        get() = !cargando && !procesando && !compraCompletada && tramo != null

    fun errorVisible(indice: Int, campo: CampoAsistente): Boolean =
        (indice to campo) in invalidos && (indice to campo) in tocados
}
