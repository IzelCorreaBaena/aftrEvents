package com.example.aftrevents.ui.formulario

import android.net.Uri

data class FormularioUiState (
    val nombre: String = "",
    val descripcion: String = "",
    val fecha: String = "",
    val horaInicio: String = "",
    val horaFin: String = "",
    val lugar: String = "",
    val lineUp: String = "",
    val precio: String = "",
    val aforo: String = "",
    val soloMayores18: Boolean = true,
    val destacado: Boolean = false,
    val errorNombre: Boolean = false,
    val errorPrecio: Boolean = false,
    val errorAforo: Boolean = false,
    val imagen: String = "",           // ruta del cartel ya guardado
    val imagenNueva: Uri? = null,      // selección pendiente de copiar al guardar
    val tieneTramos: Boolean = false,   // aforo y precio los gestionan los tramos
    val errorImagen: Boolean = false,  // falló la copia del cartel / el guardado
    val errorAforoBajo: Boolean = false, // aforo menor que las entradas ya vendidas
    val entradasVendidas: Int = 0,
    val errorTramo: Boolean = false,   // el evento se guardó pero falló crear su tramo por defecto
    val cargando: Boolean = false,     // editando: aún no se ha cargado el evento
    val guardado: Boolean = false      // guardado terminado: la pantalla debe salir
)
