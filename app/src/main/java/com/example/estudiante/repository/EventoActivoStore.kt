package com.example.estudiante.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Evento en el que se está captando: cada cupón nuevo queda asociado a él. */
data class EventoActivo(val id: Long, val nombre: String)

// Interfaz para poder reemplazarla por una versión en memoria en las pruebas
interface EventoActivoStore {
    val eventoActivo: StateFlow<EventoActivo?>
    fun seleccionar(evento: EventoActivo?)
}

/** Guarda el evento activo en SharedPreferences, para que se mantenga al cerrar la app. */
class EventoActivoPreferencias(context: Context) : EventoActivoStore {

    private val preferencias = context.applicationContext
        .getSharedPreferences("evento_activo", Context.MODE_PRIVATE)

    private val _eventoActivo = MutableStateFlow(leer())
    override val eventoActivo: StateFlow<EventoActivo?> = _eventoActivo.asStateFlow()

    override fun seleccionar(evento: EventoActivo?) {
        preferencias.edit().apply {
            if (evento == null) {
                remove(CLAVE_ID)
                remove(CLAVE_NOMBRE)
            } else {
                putLong(CLAVE_ID, evento.id)
                putString(CLAVE_NOMBRE, evento.nombre)
            }
        }.apply()
        _eventoActivo.value = evento
    }

    private fun leer(): EventoActivo? {
        if (!preferencias.contains(CLAVE_ID)) return null
        return EventoActivo(
            id = preferencias.getLong(CLAVE_ID, 0),
            nombre = preferencias.getString(CLAVE_NOMBRE, null).orEmpty()
        )
    }

    private companion object {
        const val CLAVE_ID = "id"
        const val CLAVE_NOMBRE = "nombre"
    }
}
