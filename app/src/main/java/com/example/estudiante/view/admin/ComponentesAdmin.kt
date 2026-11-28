package com.example.estudiante.view.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.example.estudiante.remote.dto.EventoDto
import com.example.estudiante.ui.theme.EncabezadoInicio
import com.example.estudiante.view.CampoTexto
import com.example.estudiante.viewmodel.UiState
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// ---------- Estructura de las pantallas de administración ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaAdmin(
    titulo: String,
    alVolver: () -> Unit,
    snackbar: SnackbarHostState,
    acciones: @Composable RowScope.() -> Unit = {},
    botonFlotante: @Composable () -> Unit = {},
    barraInferior: @Composable () -> Unit = {},
    contenido: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        topBar = {
            // Mismo azul que el encabezado del formulario
            TopAppBar(
                title = { Text(titulo) },
                navigationIcon = {
                    IconButton(onClick = alVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = acciones,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EncabezadoInicio,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = botonFlotante,
        bottomBar = barraInferior,
        content = contenido
    )
}

/** Muestra en el snackbar cada mensaje que emite el ViewModel. */
@Composable
fun MostrarMensajes(mensajes: Flow<String>, snackbar: SnackbarHostState) {
    LaunchedEffect(mensajes) {
        mensajes.collect { snackbar.showSnackbar(it) }
    }
}

// Mensajes entre pantallas: la pantalla que se cierra deja el texto y la anterior lo muestra al volver.
private const val CLAVE_MENSAJE = "mensaje"

fun NavController.volverConMensaje(mensaje: String) {
    previousBackStackEntry?.savedStateHandle?.set(CLAVE_MENSAJE, mensaje)
    popBackStack()
}

@Composable
fun MensajeAlVolver(entrada: NavBackStackEntry, snackbar: SnackbarHostState) {
    LaunchedEffect(entrada) {
        entrada.savedStateHandle.getStateFlow<String?>(CLAVE_MENSAJE, null).collect { mensaje ->
            if (mensaje != null) {
                entrada.savedStateHandle[CLAVE_MENSAJE] = null
                snackbar.showSnackbar(mensaje)
            }
        }
    }
}

// ---------- Contenido según UiState ----------

/**
 * Lista con "deslizar para actualizar" y los estados de carga, vacío y error.
 * Si una actualización falla pero ya había datos, se siguen mostrando (el error va al snackbar).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ListaConEstados(
    estado: UiState<List<T>>,
    refrescando: Boolean,
    alRefrescar: () -> Unit,
    textoVacio: String,
    modifier: Modifier = Modifier,
    encabezado: LazyListScope.() -> Unit = {},
    elementos: LazyListScope.(List<T>) -> Unit
) {
    PullToRefreshBox(
        isRefreshing = refrescando,
        onRefresh = alRefrescar,
        modifier = modifier.fillMaxSize()
    ) {
        // Siempre hay un LazyColumn, para que el gesto de actualizar funcione también en vacío o error
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            encabezado()
            when (estado) {
                UiState.Loading -> item { EstadoCargando() }
                is UiState.Error -> item { EstadoError(estado.mensaje, alRefrescar) }
                is UiState.Success ->
                    if (estado.datos.isEmpty()) item { EstadoVacio(textoVacio) }
                    else elementos(estado.datos)
            }
        }
    }
}

@Composable
fun EstadoCargando(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun EstadoVacio(texto: String, icono: ImageVector = Icons.Outlined.Inbox) {
    MensajeCentrado(icono = icono, texto = texto)
}

@Composable
fun EstadoError(mensaje: String, alReintentar: () -> Unit) {
    MensajeCentrado(icono = Icons.Outlined.CloudOff, texto = mensaje) {
        Button(onClick = alReintentar) { Text("Reintentar") }
    }
}

@Composable
private fun MensajeCentrado(
    icono: ImageVector,
    texto: String,
    accion: @Composable ColumnScope.() -> Unit = {}
) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            texto,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        accion()
    }
}

/** Pantalla de un solo elemento (detalle o formulario) con carga y error a pantalla completa. */
@Composable
fun <T> ContenidoConEstado(
    estado: UiState<T>,
    alReintentar: () -> Unit,
    relleno: PaddingValues,
    contenido: @Composable ColumnScope.(T) -> Unit
) {
    when (estado) {
        UiState.Loading -> EstadoCargando(Modifier.padding(relleno))
        is UiState.Error -> Box(Modifier.padding(relleno)) { EstadoError(estado.mensaje, alReintentar) }
        is UiState.Success -> Column(
            Modifier
                .fillMaxSize()
                .padding(relleno)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) { contenido(estado.datos) }
    }
}

// ---------- Diálogos y campos ----------

@Composable
fun DialogoConfirmacion(
    titulo: String,
    texto: String,
    textoConfirmar: String,
    alConfirmar: () -> Unit,
    alCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text(titulo) },
        text = { Text(texto) },
        confirmButton = {
            TextButton(onClick = alConfirmar) {
                Text(textoConfirmar, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = alCancelar) { Text("Cancelar") } }
    )
}

/** Selector "Todos los eventos" / un evento en particular, para filtrar listas y reportes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiltroEvento(
    eventos: List<EventoDto>,
    seleccionado: Long?,
    alSeleccionar: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    var abierto by remember { mutableStateOf(false) }
    val texto = when (seleccionado) {
        null -> "Todos los eventos"
        else -> eventos.firstOrNull { it.id == seleccionado }?.nombre ?: "Evento #$seleccionado"
    }
    ExposedDropdownMenuBox(expanded = abierto, onExpandedChange = { abierto = it }, modifier = modifier) {
        OutlinedTextField(
            value = texto,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text("Evento") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(text = { Text("Todos los eventos") }, onClick = { abierto = false; alSeleccionar(null) })
            eventos.forEach { evento ->
                DropdownMenuItem(
                    text = { Text(evento.nombre) },
                    onClick = { abierto = false; alSeleccionar(evento.id) }
                )
            }
        }
    }
}

private val formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy")

fun LocalDate.aTexto(): String = format(formatoFecha)

fun textoFecha(iso: String): String = runCatching { LocalDate.parse(iso).aTexto() }.getOrDefault(iso)

/**
 * Campo de fecha de solo lectura que abre el calendario del sistema (igual que en el formulario).
 * [fechaMaxima] limita el calendario, ej: la fecha de nacimiento no puede ser futura.
 */
@Composable
fun CampoFecha(
    fecha: LocalDate?,
    alCambiar: (LocalDate) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    error: String?,
    fechaMaxima: LocalDate? = null
) {
    val contexto = LocalContext.current
    val inicial = fecha ?: LocalDate.now()
    CampoTexto(
        valor = fecha?.aTexto().orEmpty(),
        alCambiar = { },
        etiqueta = etiqueta,
        icono = icono,
        error = error,
        iconoFinal = Icons.Outlined.DateRange,
        alHacerClic = {
            android.app.DatePickerDialog(
                contexto,
                { _, anio, mes, dia -> alCambiar(LocalDate.of(anio, mes + 1, dia)) },
                inicial.year, inicial.monthValue - 1, inicial.dayOfMonth
            ).apply {
                fechaMaxima?.let {
                    datePicker.maxDate = it.atTime(23, 59).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
            }.show()
        }
    )
}

@Composable
fun BotonSecundario(texto: String, icono: ImageVector, alPresionar: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(onClick = alPresionar, shape = MaterialTheme.shapes.medium, modifier = modifier.height(52.dp)) {
        Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text(texto)
    }
}
