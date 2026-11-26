package com.example.aftrevents

import android.app.Application
import com.example.aftrevents.data.local.AftrDatabase
import com.example.aftrevents.data.repository.EventoRepository
import com.example.aftrevents.data.repository.RrppRepository

// Crea la base de datos y los repositorios una sola vez para toda la app
class AftrApplication : Application() {
    val database by lazy { AftrDatabase.obtener(this) }
    val repository by lazy { EventoRepository(database.eventoDao()) }
    val rrppRepository by lazy { RrppRepository(database.rrppDao()) }
}
