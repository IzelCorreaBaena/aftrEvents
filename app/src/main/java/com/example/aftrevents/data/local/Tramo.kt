package com.example.aftrevents.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Tramo de precio de un evento. Invariante: 0 <= vendidas <= cantidad. */
@Entity(
    tableName = "tramos",
    foreignKeys = [ForeignKey(
        entity = Evento::class,
        parentColumns = ["id"],
        childColumns = ["eventoId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("eventoId")]
)
data class Tramo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventoId: Long,
    val nombre: String,
    val precio: Double,
    val cantidad: Int,
    val vendidas: Int = 0,
    val orden: Int = 0
) {
    fun restantes(): Int = cantidad - vendidas

    fun agotado(): Boolean = vendidas >= cantidad
}
