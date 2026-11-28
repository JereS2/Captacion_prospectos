package com.example.estudiante.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.estudiante.data.external.Feriado
import com.example.estudiante.data.external.FeriadosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Feriados de Chile del año en curso (API externa Nager.Date), para planificar eventos. */
class FeriadosViewModel(
    private val repository: FeriadosRepository,
    // Se recibe por constructor para poder fijar "hoy" en las pruebas
    private val hoy: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    val anio: Int = hoy().year

    private val _estado = MutableStateFlow<UiState<List<Feriado>>>(UiState.Loading)
    val estado: StateFlow<UiState<List<Feriado>>> = _estado.asStateFlow()

    private val _refrescando = MutableStateFlow(false)
    val refrescando: StateFlow<Boolean> = _refrescando.asStateFlow()

    init {
        cargar()
    }

    /** [forzar] = true vuelve a consultar la API aunque el año ya esté en caché. */
    fun cargar(forzar: Boolean = false) {
        viewModelScope.launch {
            if (_estado.value is UiState.Success) _refrescando.value = true else _estado.value = UiState.Loading
            _estado.value = repository.feriados(anio, forzar).aUiState()
            _refrescando.value = false
        }
    }

    fun yaPaso(feriado: Feriado): Boolean = feriado.fecha.isBefore(hoy())

    fun esHoy(feriado: Feriado): Boolean = feriado.fecha == hoy()

    /** El siguiente feriado desde hoy (incluido), o null si ya pasaron todos los del año. */
    fun proximo(feriados: List<Feriado>): Feriado? = feriados.firstOrNull { !yaPaso(it) }

    fun diasHasta(feriado: Feriado): Long = ChronoUnit.DAYS.between(hoy(), feriado.fecha)
}
