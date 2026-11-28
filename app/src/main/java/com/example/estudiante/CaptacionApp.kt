package com.example.estudiante

import android.app.Application
import android.content.Context
import com.example.estudiante.model.AppDatabase
import com.example.estudiante.remote.ClienteApi
import com.example.estudiante.remote.EventoApi
import com.example.estudiante.remote.ProspectoApi
import com.example.estudiante.repository.EventoActivoPreferencias
import com.example.estudiante.repository.EventoActivoStore
import com.example.estudiante.repository.EventoRepository
import com.example.estudiante.repository.ProspectoRepository

/**
 * Inyección de dependencias manual: se crea cada pieza una sola vez y los ViewModels
 * las reciben por constructor (en las pruebas se les pasan mocks).
 */
class AppContainer(context: Context) {

    private val baseDatos by lazy { AppDatabase.getDatabase(context) }

    private val prospectoApi: ProspectoApi by lazy {
        ClienteApi.retrofit(BuildConfig.PROSPECTOS_BASE_URL).create(ProspectoApi::class.java)
    }
    private val eventoApi: EventoApi by lazy {
        ClienteApi.retrofit(BuildConfig.EVENTOS_BASE_URL).create(EventoApi::class.java)
    }

    val prospectoRepository by lazy { ProspectoRepository(baseDatos.estudianteDao(), prospectoApi) }
    val eventoRepository by lazy { EventoRepository(eventoApi) }
    val eventoActivoStore: EventoActivoStore by lazy { EventoActivoPreferencias(context) }
}

class CaptacionApp : Application() {
    val contenedor: AppContainer by lazy { AppContainer(this) }
}
