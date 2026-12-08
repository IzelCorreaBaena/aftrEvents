package com.example.aftrevents.data.local

import androidx.room.Embedded
import androidx.room.Relation

/** Entrada junto con su evento y su tramo (para "Mis entradas"). */
data class EntradaConEvento(
    @Embedded val entrada: Entrada,
    @Relation(parentColumn = "eventoId", entityColumn = "id")
    val evento: Evento,
    @Relation(parentColumn = "tramoId", entityColumn = "id")
    val tramo: Tramo
)
