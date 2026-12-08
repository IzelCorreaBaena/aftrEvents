package com.example.aftrevents.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
@Database(
    entities = [Evento::class, Rrpp::class, Tramo::class, Entrada::class],
    version = 4,
    exportSchema = false
)
abstract class AftrDatabase : RoomDatabase() {
    abstract fun eventoDao(): EventoDao
    abstract fun rrppDao(): RrppDao
    abstract fun tramoDao(): TramoDao
    abstract fun entradaDao(): EntradaDao

    companion object {
        @Volatile
        private var INSTANCIA: AftrDatabase? = null
        fun obtener(context: Context): AftrDatabase =
            INSTANCIA ?: synchronized(this) {
                INSTANCIA ?: Room.databaseBuilder(
                    context.applicationContext,
                    AftrDatabase::class.java,
                    "aftr.db"
                ).fallbackToDestructiveMigration(true).build().also { INSTANCIA = it }
            }
    }
}
