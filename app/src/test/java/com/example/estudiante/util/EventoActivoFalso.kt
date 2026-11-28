package com.example.estudiante.util

import com.example.estudiante.repository.EventoActivo
import com.example.estudiante.repository.EventoActivoStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Versión en memoria del evento activo (la real usa SharedPreferences). */
class EventoActivoFalso(inicial: EventoActivo? = null) : EventoActivoStore {
    private val _eventoActivo = MutableStateFlow(inicial)
    override val eventoActivo: StateFlow<EventoActivo?> = _eventoActivo

    override fun seleccionar(evento: EventoActivo?) {
        _eventoActivo.value = evento
    }
}
