package com.example.aftrevents.data.local

import androidx.room.PrimaryKey
import androidx.room.Entity

@Entity(tableName = "eventos")
data class Evento(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nombre: String,
    val descripcion: String,
    val fecha: String,
    val horaInicio: String,
    val horaFin: String,
    val lugar: String,
    val lineUp: String,
    val precioDesde: Double,
    val aforo: Int,
    val entradasCompradas: Int,
    val imagen: String,
    val soloMayores18: Boolean = true,   // Checkbox del formulario
    val destacado: Boolean = false       // Checkbox del formulario
) {
    fun artistas(): List<String> =
        lineUp.lines().map { it.trim() }.filter { it.isNotEmpty() }

    fun entradasRestantes(): Int = aforo - entradasCompradas

    fun estaAgotado(): Boolean = entradasRestantes() <= 0

    fun conEntradaComprada(): Evento {
        check(!estaAgotado()) { "No quedan entradas" }
        return copy(entradasCompradas = entradasCompradas + 1)
    }
}

