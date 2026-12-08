package com.example.aftrevents.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "rrpp",
    foreignKeys = [ForeignKey(
        entity = Evento::class,
        parentColumns = ["id"],
        childColumns = ["eventoId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [
        Index("eventoId"),
        Index(value = ["email"], unique = true)     // no puede haber dos RRPP con el mismo email
    ]
)
data class Rrpp(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventoId: Long,
    val nombre: String,
    val apellido: String,
    val email: String,
    val telefono: String,
    val comision: Double,
    val entradasVendidas: Int = 0,
    val activo: Boolean = true
) {
    fun iniciales(): String = (nombre.trim().take(1) + apellido.trim().take(1)).uppercase()

    fun codigo(): String = iniciales() + id

    fun enlace(): String = "https://aftr.app/e/$eventoId?r=${codigo()}"

    fun comisionGenerada(): Double = comision * entradasVendidas

    fun alternarActivo(): Rrpp = copy(activo = !activo)

    fun conVentaSumada(): Rrpp = copy(entradasVendidas = entradasVendidas + 1)

    companion object {
        fun normalizarEmail(email: String): String = email.trim().lowercase()
        fun normalizarTelefono(telefono: String): String = telefono.filter { it.isDigit() }
        fun esTelefonoValido(telefono: String): Boolean = normalizarTelefono(telefono).length in 9..15
    }
}