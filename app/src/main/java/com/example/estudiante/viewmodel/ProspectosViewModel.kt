package com.example.estudiante.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.estudiante.remote.dto.EventoDto
import com.example.estudiante.remote.dto.ProspectoDto
import com.example.estudiante.repository.EventoActivoStore
import com.example.estudiante.repository.EventoRepository
import com.example.estudiante.repository.ProspectoRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Prospectos que ya están en el servidor, filtrados por evento (por defecto, el activo). */
class ProspectosViewModel(
    private val prospectoRepository: ProspectoRepository,
    private val eventoRepository: EventoRepository,
    eventoActivoStore: EventoActivoStore
) : ViewModel() {

    private val _estado = MutableStateFlow<UiState<List<ProspectoDto>>>(UiState.Loading)
    val estado: StateFlow<UiState<List<ProspectoDto>>> = _estado.asStateFlow()

    private val _refrescando = MutableStateFlow(false)
    val refrescando: StateFlow<Boolean> = _refrescando.asStateFlow()

    // null = todos los eventos
    private val _filtroEventoId = MutableStateFlow(eventoActivoStore.eventoActivo.value?.id)
    val filtroEventoId: StateFlow<Long?> = _filtroEventoId.asStateFlow()

    private val _eventos = MutableStateFlow<List<EventoDto>>(emptyList())
    val eventos: StateFlow<List<EventoDto>> = _eventos.asStateFlow()

    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes: Flow<String> = _mensajes.receiveAsFlow()

    private var carga: Job? = null

    fun cargar() {
        // Si cambia el filtro mientras se carga, la respuesta anterior ya no sirve
        carga?.cancel()
        carga = viewModelScope.launch {
            if (_eventos.value.isEmpty()) {
                // Solo para el selector: si ms-eventos no responde, se puede filtrar igual por "Todos"
                eventoRepository.listar().onSuccess { _eventos.value = it }
            }

            val habiaDatos = _estado.value is UiState.Success
            if (habiaDatos) _refrescando.value = true else _estado.value = UiState.Loading

            val resultado = prospectoRepository.listarRemotos(_filtroEventoId.value)
            _refrescando.value = false
            resultado
                .onSuccess { _estado.value = UiState.Success(it) }
                .onFailure { error ->
                    if (habiaDatos) _mensajes.send(error.message.orEmpty())
                    else _estado.value = UiState.Error(error.message.orEmpty())
                }
        }
    }

    fun cambiarFiltro(eventoId: Long?) {
        if (eventoId == _filtroEventoId.value) return
        _filtroEventoId.value = eventoId
        // Se muestra "cargando" para no dejar en pantalla la lista del filtro anterior
        _estado.value = UiState.Loading
        cargar()
    }
}
