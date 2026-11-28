package com.example.estudiante.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.estudiante.repository.EventoActivo
import com.example.estudiante.repository.EventoActivoStore
import com.example.estudiante.repository.ProspectoRepository
import com.example.estudiante.repository.ResultadoSincronizacion
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Panel de administración: evento activo, cupones pendientes y sincronización manual. */
class AdminViewModel(
    private val prospectoRepository: ProspectoRepository,
    private val eventoActivoStore: EventoActivoStore
) : ViewModel() {

    val eventoActivo: StateFlow<EventoActivo?> = eventoActivoStore.eventoActivo

    val pendientes: StateFlow<Int> = prospectoRepository.contarPendientes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _sincronizando = MutableStateFlow(false)
    val sincronizando: StateFlow<Boolean> = _sincronizando.asStateFlow()

    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes: Flow<String> = _mensajes.receiveAsFlow()

    fun sincronizarPendientes() {
        if (_sincronizando.value) return
        _sincronizando.value = true
        viewModelScope.launch {
            val mensaje = prospectoRepository.sincronizarPendientes().fold(
                onSuccess = ::resumir,
                onFailure = { it.message ?: "NO SE PUDO SINCRONIZAR" }
            )
            _sincronizando.value = false
            _mensajes.send(mensaje)
        }
    }

    fun quitarEventoActivo() {
        eventoActivoStore.seleccionar(null)
        _mensajes.trySend("LOS PRÓXIMOS CUPONES SE GUARDARÁN SIN EVENTO")
    }

    private fun resumir(resultado: ResultadoSincronizacion): String = when {
        resultado.enviados == 0 -> "NO HAY CUPONES PENDIENTES"
        resultado.rechazados.isEmpty() -> "${resultado.sincronizados} CUPÓN(ES) SINCRONIZADO(S)"
        else -> "${resultado.sincronizados} SINCRONIZADO(S), ${resultado.rechazados.size} RECHAZADO(S). " +
            resultado.rechazados.first()
    }
}
