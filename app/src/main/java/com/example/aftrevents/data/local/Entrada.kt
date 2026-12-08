package com.example.aftrevents.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class EstadoEntrada { VALIDA, USADA }

/** Entrada individual comprada. `codigo` es un UUID v4 y es lo único que va en el QR. */
@Entity(
    tableName = "entradas",
    foreignKeys = [
        ForeignKey(
            entity = Evento::class,
            parentColumns = ["id"],
            childColumns = ["eventoId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Tramo::class,
            parentColumns = ["id"],
            childColumns = ["tramoId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Rrpp::class,
            parentColumns = ["id"],
            childColumns = ["rrppId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["codigo"], unique = true),
        Index("eventoId"),
        Index("tramoId"),
        Index("rrppId")
    ]
)
data class Entrada(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val codigo: String,
    val eventoId: Long,
    val tramoId: Long,
    val rrppId: Long? = null,
    val nombre: String,
    val apellidos: String,
    val documento: String,
    val email: String,
    val precioPagado: Double,
    val estado: EstadoEntrada = EstadoEntrada.VALIDA,
    val fechaCompra: Long,
    val fechaValidacion: Long? = null
)
