package com.example.aftrevents.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.aftrevents.R

sealed class Pantalla(val ruta: String){
    data object Cartelera: Pantalla("cartelera")
    data object Entradas: Pantalla("entradas")
    data object Rrpp: Pantalla("rrpp")

    data object AccesoRrpp : Pantalla("acceso_rrpp")

    data object PanelRrpp : Pantalla("panel_rrpp/{rrppId}") {
        fun crearRuta(rrppId: Long) = "panel_rrpp/$rrppId"
    }

    data object RrppEvento : Pantalla("rrpp_evento/{eventoId}") {
        fun crearRuta(eventoId: Long) = "rrpp_evento/$eventoId"
    }

    data object Compra : Pantalla("Compra/{eventoId}") {
        fun crearRuta(eventoId: Long) = "Compra/$eventoId"
    }

    data object Escaner : Pantalla("Escaner/{rrppId}/{eventoId}") {
        fun crearRuta(rrppId: Long, eventoId: Long) = "Escaner/$rrppId/$eventoId"
    }

    data object Tramos : Pantalla("Tramos/{eventoId}") {
        fun crearRuta(eventoId: Long) = "Tramos/$eventoId"
    }

    data object Detalle: Pantalla("detalle/{eventoId}"){
        fun crearRuta(eventoId: Long) = "detalle/$eventoId"
    }
    data object Formulario: Pantalla("formulario?eventoId={eventoId}"){
        fun crearRuta(eventoId: Long? = null) = if (eventoId == null) "formulario" else "formulario?eventoId=$eventoId"
    }
}


data class ItemBarra(
    val pantalla: Pantalla,
    @param:DrawableRes val icono: Int,
    @param:StringRes val titulo: Int
)

val itemsBarra = listOf(
    ItemBarra(Pantalla.Cartelera, R.drawable.ic_explore, R.string.tab_explorar),
    ItemBarra(Pantalla.Entradas, R.drawable.ic_ticket, R.string.tab_entradas),
    ItemBarra(Pantalla.Rrpp, R.drawable.ic_rrpp, R.string.tab_rrpp)
)