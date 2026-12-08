package com.example.aftrevents.domain

import com.example.aftrevents.data.local.Entrada

sealed class ResultadoCompra {
    data class Exito(val entradas: List<Entrada>) : ResultadoCompra()

    /** Cantidad fuera de 1..MAX_ENTRADAS_POR_COMPRA o asistentes.size != cantidad. */
    data object CantidadInvalida : ResultadoCompra()

    /** La compra supera el stock restante del tramo activo (se rechaza entera). */
    data class SinStock(val restantes: Int) : ResultadoCompra()

    /** El tramo no existe, no es del evento, está agotado o no es el tramo activo. */
    data object TramoAgotado : ResultadoCompra()

    data class DatosInvalidos(val errores: List<ErrorAsistente>) : ResultadoCompra()

    data object EventoInexistente : ResultadoCompra()
}
