package com.example.aftrevents.domain

import com.example.aftrevents.data.local.Entrada

sealed class ResultadoValidacion {
    data class Valida(val entrada: Entrada, val tramoNombre: String = "") : ResultadoValidacion()
    data object NoExiste : ResultadoValidacion()
    data object OtroEvento : ResultadoValidacion()
    data class YaUsada(val fechaValidacion: Long) : ResultadoValidacion()
    data object NoAutorizado : ResultadoValidacion()
}
