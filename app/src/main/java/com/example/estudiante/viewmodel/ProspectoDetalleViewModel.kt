package com.example.estudiante.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.estudiante.remote.dto.ProspectoDto
import com.example.estudiante.repository.ProspectoRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class ProspectoDetalleViewModel(
    private val id: String,
    private val repository: ProspectoRepository
) : ViewModel() {

    private val _estado = MutableStateFlow<UiState<ProspectoDto>>(UiState.Loading)
    val estado: StateFlow<UiState<ProspectoDto>> = _estado.asStateFlow()

    private val _eliminando = MutableStateFlow(false)
    val eliminando: StateFlow<Boolean> = _eliminando.asStateFlow()

    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes: Flow<String> = _mensajes.receiveAsFlow()

    /** Se llama al mostrar la pantalla, también al volver de la edición. */
    fun cargar() {
        viewModelScope.launch {
            val habiaDatos = _estado.value is UiState.Success
            if (!habiaDatos) _estado.value = UiState.Loading
            repository.obtenerRemoto(id)
                .onSuccess { _estado.value = UiState.Success(it) }
                .onFailure { error ->
                    if (habiaDatos) _mensajes.send(error.message.orEmpty())
                    else _estado.value = UiState.Error(error.message.orEmpty())
                }
        }
    }

    fun eliminar(alEliminar: () -> Unit) {
        if (_eliminando.value) return
        _eliminando.value = true
        viewModelScope.launch {
            val resultado = repository.eliminarRemoto(id)
            _eliminando.value = false
            resultado
                .onSuccess { alEliminar() }
                .onFailure { _mensajes.send(it.message.orEmpty()) }
        }
    }
}
