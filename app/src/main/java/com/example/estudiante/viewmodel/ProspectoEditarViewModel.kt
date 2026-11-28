package com.example.estudiante.viewmodel

import androidx.lifecycle.viewModelScope
import com.example.estudiante.remote.dto.ProspectoDto
import com.example.estudiante.repository.ProspectoRepository
import com.example.estudiante.repository.aDto
import com.example.estudiante.repository.aFormulario
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Edición de un prospecto del servidor. Hereda de FormularioViewModel, así que los filtros
 * y las validaciones son exactamente las del kiosco.
 */
class ProspectoEditarViewModel(
    private val id: String,
    private val repository: ProspectoRepository
) : FormularioViewModel() {

    private val _carga = MutableStateFlow<UiState<Unit>>(UiState.Loading)
    val carga: StateFlow<UiState<Unit>> = _carga.asStateFlow()

    private val _guardando = MutableStateFlow(false)
    val guardando: StateFlow<Boolean> = _guardando.asStateFlow()

    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes: Flow<String> = _mensajes.receiveAsFlow()

    // Se guarda para conservar id, evento y fecha de captura al enviar el PUT
    private var original: ProspectoDto? = null

    init {
        cargar()
    }

    fun cargar() {
        _carga.value = UiState.Loading
        viewModelScope.launch {
            repository.obtenerRemoto(id)
                .onSuccess {
                    original = it
                    _estado.value = it.aFormulario()
                    _carga.value = UiState.Success(Unit)
                }
                .onFailure { _carga.value = UiState.Error(it.message.orEmpty()) }
        }
    }

    fun guardar(alGuardar: () -> Unit) {
        val base = original ?: return
        if (_guardando.value) return
        // Se validan todos los pasos (sin cortar en el primero) para marcar todos los errores a la vez
        val pasos = listOf(
            validarDatosPersonales(),
            validarActividadActual(),
            validarSedes(),
            validarCarreras(),
            validarInteres()
        )
        if (!pasos.all { it }) {
            _mensajes.trySend("REVISA LOS CAMPOS MARCADOS EN ROJO")
            return
        }

        _guardando.value = true
        viewModelScope.launch {
            val resultado = repository.actualizarRemoto(id, _estado.value.aDto(base))
            _guardando.value = false
            resultado
                .onSuccess { original = it; alGuardar() }
                // 409 llega como "ESTE RUT YA ESTÁ REGISTRADO"
                .onFailure { _mensajes.send(it.message.orEmpty()) }
        }
    }
}
