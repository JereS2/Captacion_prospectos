package com.example.estudiante.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.estudiante.data.external.Feriado
import com.example.estudiante.data.external.FeriadosRepository
import com.example.estudiante.remote.dto.EstadoEvento
import com.example.estudiante.remote.dto.EventoDto
import com.example.estudiante.remote.dto.TipoEvento
import com.example.estudiante.repository.EventoActivoStore
import com.example.estudiante.repository.EventoRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class EventoFormState(
    val nombre: String = "",
    val establecimiento: String = "",
    val comuna: String = "",
    val fecha: LocalDate? = null,
    val tipo: TipoEvento? = null,
    val estado: EstadoEvento = EstadoEvento.PLANIFICADO,
    val errores: EventoErrores = EventoErrores()
)

data class EventoErrores(
    val nombre: String? = null,
    val establecimiento: String? = null,
    val comuna: String? = null,
    val fecha: String? = null,
    val tipo: String? = null
) {
    val hayErrores: Boolean get() = listOfNotNull(nombre, establecimiento, comuna, fecha, tipo).isNotEmpty()
}

/** Crear (eventoId = null) o editar un evento. Las reglas son las mismas que valida ms-eventos. */
class EventoFormularioViewModel(
    private val eventoId: Long?,
    private val repository: EventoRepository,
    private val eventoActivoStore: EventoActivoStore,
    private val feriadosRepository: FeriadosRepository
) : ViewModel() {

    // Si la fecha elegida es feriado se muestra un aviso. No impide guardar: hay ferias en fin de semana.
    private val _feriado = MutableStateFlow<Feriado?>(null)
    val feriado: StateFlow<Feriado?> = _feriado.asStateFlow()
    private var consultaFeriado: Job? = null

    val esNuevo: Boolean = eventoId == null

    // Solo al editar hay algo que cargar antes de mostrar el formulario
    private val _carga = MutableStateFlow<UiState<Unit>>(if (esNuevo) UiState.Success(Unit) else UiState.Loading)
    val carga: StateFlow<UiState<Unit>> = _carga.asStateFlow()

    private val _formulario = MutableStateFlow(EventoFormState())
    val formulario: StateFlow<EventoFormState> = _formulario.asStateFlow()

    private val _guardando = MutableStateFlow(false)
    val guardando: StateFlow<Boolean> = _guardando.asStateFlow()

    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes: Flow<String> = _mensajes.receiveAsFlow()

    init {
        if (!esNuevo) cargar()
    }

    fun cargar() {
        val id = eventoId ?: return
        _carga.value = UiState.Loading
        viewModelScope.launch {
            repository.obtener(id)
                .onSuccess { e ->
                    _formulario.value = EventoFormState(
                        nombre = e.nombre,
                        establecimiento = e.establecimiento,
                        comuna = e.comuna,
                        fecha = runCatching { LocalDate.parse(e.fecha) }.getOrNull(),
                        tipo = e.tipo,
                        estado = e.estado ?: EstadoEvento.PLANIFICADO
                    )
                    _formulario.value.fecha?.let(::revisarFeriado)
                    _carga.value = UiState.Success(Unit)
                }
                .onFailure { _carga.value = UiState.Error(it.message.orEmpty()) }
        }
    }

    fun onNombreChange(valor: String) =
        _formulario.update { it.copy(nombre = valor.take(120), errores = it.errores.copy(nombre = null)) }

    fun onEstablecimientoChange(valor: String) =
        _formulario.update { it.copy(establecimiento = valor.take(120), errores = it.errores.copy(establecimiento = null)) }

    fun onComunaChange(valor: String) =
        _formulario.update { it.copy(comuna = valor.take(60), errores = it.errores.copy(comuna = null)) }

    fun onFechaChange(valor: LocalDate) {
        _formulario.update { it.copy(fecha = valor, errores = it.errores.copy(fecha = null)) }
        revisarFeriado(valor)
    }

    // Consulta la API de feriados (o su caché). Si falla, simplemente no hay aviso.
    private fun revisarFeriado(fecha: LocalDate) {
        consultaFeriado?.cancel()
        _feriado.value = null
        consultaFeriado = viewModelScope.launch {
            _feriado.value = feriadosRepository.feriadoEn(fecha)
        }
    }

    fun onTipoChange(valor: TipoEvento) =
        _formulario.update { it.copy(tipo = valor, errores = it.errores.copy(tipo = null)) }

    fun onEstadoChange(valor: EstadoEvento) = _formulario.update { it.copy(estado = valor) }

    fun validar(): Boolean {
        val f = _formulario.value
        val errores = EventoErrores(
            nombre = when {
                f.nombre.isBlank() -> "NO PUEDE ESTAR VACÍO"
                f.nombre.trim().length < 3 -> "NOMBRE MUY CORTO"
                else -> null
            },
            establecimiento = if (f.establecimiento.isBlank()) "NO PUEDE ESTAR VACÍO" else null,
            comuna = when {
                f.comuna.isBlank() -> "NO PUEDE ESTAR VACÍO"
                f.comuna.trim().length < 3 -> "COMUNA NO VÁLIDA"
                else -> null
            },
            fecha = if (f.fecha == null) "DEBE SELECCIONAR FECHA" else null,
            tipo = if (f.tipo == null) "DEBE SELECCIONAR UN TIPO" else null
        )
        _formulario.update { it.copy(errores = errores) }
        return !errores.hayErrores
    }

    /** Guarda en el servidor; [alGuardar] recibe el mensaje a mostrar en la pantalla anterior. */
    fun guardar(alGuardar: (String) -> Unit) {
        if (_guardando.value || !validar()) return
        val f = _formulario.value
        val dto = EventoDto(
            nombre = f.nombre.trim(),
            establecimiento = f.establecimiento.trim(),
            comuna = f.comuna.trim(),
            fecha = requireNotNull(f.fecha).toString(),
            tipo = requireNotNull(f.tipo),
            estado = f.estado
        )
        _guardando.value = true
        viewModelScope.launch {
            val resultado = if (eventoId == null) repository.crear(dto) else repository.actualizar(eventoId, dto)
            _guardando.value = false
            resultado
                .onSuccess { guardado ->
                    // Si se editó el evento activo, se actualiza su nombre en el panel
                    val activo = eventoActivoStore.eventoActivo.value
                    if (activo != null && activo.id == guardado.id) {
                        eventoActivoStore.seleccionar(activo.copy(nombre = guardado.nombre))
                    }
                    alGuardar(if (esNuevo) "EVENTO CREADO" else "EVENTO ACTUALIZADO")
                }
                .onFailure { _mensajes.send(it.message.orEmpty()) }
        }
    }
}
