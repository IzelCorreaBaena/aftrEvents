package com.example.aftrevents

import android.app.Application
import com.example.aftrevents.data.local.AftrDatabase
import com.example.aftrevents.data.repository.CompraRepository
import com.example.aftrevents.data.repository.EntradaRepository
import com.example.aftrevents.data.repository.EventoRepository
import com.example.aftrevents.data.repository.RrppRepository
import com.example.aftrevents.data.repository.TramoRepository
import com.example.aftrevents.data.storage.ImagenStorage
import com.example.aftrevents.data.seguridad.OrganizadorAuth
import com.example.aftrevents.data.seguridad.PreferenciasAlmacenPin

// Crea la base de datos y los repositorios una sola vez para toda la app
class AftrApplication : Application() {
    val database by lazy { AftrDatabase.obtener(this) }
    val repository by lazy { EventoRepository(database.eventoDao(), database.tramoDao()) }
    val rrppRepository by lazy { RrppRepository(database.rrppDao()) }
    val compraRepository by lazy { CompraRepository(database) }
    val entradaRepository by lazy { EntradaRepository(database.entradaDao(), database.rrppDao()) }
    val tramoRepository by lazy { TramoRepository(database.tramoDao()) }
    val imagenStorage by lazy { ImagenStorage(this) }
    val organizadorAuth by lazy { OrganizadorAuth(PreferenciasAlmacenPin(this)) }
}
