package com.example.estudiante.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.estudiante.remote.dto.CarreraReporteDto
import com.example.estudiante.remote.dto.EventoDto
import com.example.estudiante.repository.EventoActivoStore
import com.example.estudiante.repository.EventoRepository
import com.example.estudiante.repository.ProspectoRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Carreras más elegidas (GET /reportes/carreras), en total o por evento. */
class ReporteViewModel(
    private val prospectoRepository: ProspectoRepository,
    private val eventoRepository: EventoRepository,
    eventoActivoStore: EventoActivoStore
) : ViewModel() {

    private val _estado = MutableStateFlow<UiState<List<CarreraReporteDto>>>(UiState.Loading)
    val estado: StateFlow<UiState<List<CarreraReporteDto>>> = _estado.asStateFlow()

    private val _refrescando = MutableStateFlow(false)
    val refrescando: StateFlow<Boolean> = _refrescando.asStateFlow()

    private val _filtroEventoId = MutableStateFlow(eventoActivoStore.eventoActivo.value?.id)
    val filtroEventoId: StateFlow<Long?> = _filtroEventoId.asStateFlow()

    private val _eventos = MutableStateFlow<List<EventoDto>>(emptyList())
    val eventos: StateFlow<List<EventoDto>> = _eventos.asStateFlow()

    private var carga: Job? = null

    init {
        cargar()
    }

    fun cargar() {
        carga?.cancel()
        carga = viewModelScope.launch {
            if (_eventos.value.isEmpty()) eventoRepository.listar().onSuccess { _eventos.value = it }

            // En el reporte un error reemplaza los datos: un conteo viejo podría confundir
            if (_estado.value is UiState.Success) _refrescando.value = true else _estado.value = UiState.Loading
            _estado.value = prospectoRepository.reporteCarreras(_filtroEventoId.value).aUiState()
            _refrescando.value = false
        }
    }

    fun cambiarFiltro(eventoId: Long?) {
        if (eventoId == _filtroEventoId.value) return
        _filtroEventoId.value = eventoId
        _estado.value = UiState.Loading
        cargar()
    }
}
