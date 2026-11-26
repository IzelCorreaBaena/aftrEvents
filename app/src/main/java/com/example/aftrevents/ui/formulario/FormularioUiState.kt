package com.example.aftrevents.ui.formulario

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
    val errorAforo: Boolean = false
)
