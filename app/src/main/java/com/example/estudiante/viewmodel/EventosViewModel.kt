package com.example.estudiante.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.estudiante.remote.dto.EventoDto
import com.example.estudiante.repository.EventoActivo
import com.example.estudiante.repository.EventoActivoStore
import com.example.estudiante.repository.EventoRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EventosViewModel(
    private val repository: EventoRepository,
    private val eventoActivoStore: EventoActivoStore
) : ViewModel() {

    private val _estado = MutableStateFlow<UiState<List<EventoDto>>>(UiState.Loading)
    val estado: StateFlow<UiState<List<EventoDto>>> = _estado.asStateFlow()

    // Separado de Loading: al deslizar para actualizar, la lista actual sigue visible
    private val _refrescando = MutableStateFlow(false)
    val refrescando: StateFlow<Boolean> = _refrescando.asStateFlow()

    val eventoActivo: StateFlow<EventoActivo?> = eventoActivoStore.eventoActivo

    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes: Flow<String> = _mensajes.receiveAsFlow()

    /** Se llama cada vez que la pantalla aparece (también al volver del formulario). */
    fun cargar() {
        viewModelScope.launch {
            val habiaDatos = _estado.value is UiState.Success
            if (habiaDatos) _refrescando.value = true else _estado.value = UiState.Loading

            val resultado = repository.listar()
            _refrescando.value = false
            resultado
                .onSuccess { eventos ->
                    _estado.value = UiState.Success(eventos)
                    actualizarNombreActivo(eventos)
                }
                .onFailure { error ->
                    // Si ya había una lista, se conserva y el error solo se avisa
                    if (habiaDatos) _mensajes.send(error.message.orEmpty())
                    else _estado.value = UiState.Error(error.message.orEmpty())
                }
        }
    }

    fun seleccionarActivo(evento: EventoDto) {
        val id = evento.id ?: return
        eventoActivoStore.seleccionar(EventoActivo(id, evento.nombre))
        _mensajes.trySend("EVENTO ACTIVO: ${evento.nombre.uppercase()}")
    }

    fun eliminar(evento: EventoDto) {
        val id = evento.id ?: return
        viewModelScope.launch {
            repository.eliminar(id)
                .onSuccess {
                    _estado.update { actual ->
                        (actual as? UiState.Success)?.let { UiState.Success(it.datos.filterNot { e -> e.id == id }) } ?: actual
                    }
                    // Los cupones nuevos no pueden quedar asociados a un evento que ya no existe
                    if (eventoActivoStore.eventoActivo.value?.id == id) eventoActivoStore.seleccionar(null)
                    _mensajes.send("EVENTO ELIMINADO")
                }
                .onFailure { _mensajes.send(it.message.orEmpty()) }
        }
    }

    // Mantiene el evento activo al día con el servidor: si lo renombraron se usa el nombre nuevo,
    // y si lo eliminaron (por ejemplo desde otro equipo) se quita, para no asociarle cupones nuevos.
    private suspend fun actualizarNombreActivo(eventos: List<EventoDto>) {
        val activo = eventoActivoStore.eventoActivo.value ?: return
        val actual = eventos.firstOrNull { it.id == activo.id }
        when {
            actual == null -> {
                eventoActivoStore.seleccionar(null)
                _mensajes.send("EL EVENTO ACTIVO YA NO EXISTE. ELIGE OTRO")
            }
            actual.nombre != activo.nombre -> eventoActivoStore.seleccionar(activo.copy(nombre = actual.nombre))
        }
    }
}
