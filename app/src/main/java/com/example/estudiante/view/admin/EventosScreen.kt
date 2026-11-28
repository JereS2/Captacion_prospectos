package com.example.estudiante.view.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.remote.dto.EventoDto
import com.example.estudiante.viewmodel.EventosViewModel

@Composable
fun EventosScreen(navController: NavController, entrada: NavBackStackEntry, viewModel: EventosViewModel) {
    val estado by viewModel.estado.collectAsState()
    val refrescando by viewModel.refrescando.collectAsState()
    val eventoActivo by viewModel.eventoActivo.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var porEliminar by remember { mutableStateOf<EventoDto?>(null) }

    MostrarMensajes(viewModel.mensajes, snackbar)
    MensajeAlVolver(entrada, snackbar)
    // Se recarga cada vez que se muestra la pantalla, así se ven los cambios hechos en el formulario
    LaunchedEffect(Unit) { viewModel.cargar() }

    PantallaAdmin(
        titulo = "Eventos",
        alVolver = { navController.popBackStack() },
        snackbar = snackbar,
        acciones = {
            // Atajo para revisar feriados antes de programar un evento
            IconButton(onClick = { navController.navigate(Rutas.FERIADOS) }) {
                Icon(Icons.Outlined.Celebration, contentDescription = "Ver feriados")
            }
        },
        botonFlotante = {
            ExtendedFloatingActionButton(
                onClick = { navController.navigate(Rutas.eventoFormulario()) },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Nuevo evento") }
            )
        }
    ) { relleno ->
        ListaConEstados(
            estado = estado,
            refrescando = refrescando,
            alRefrescar = viewModel::cargar,
            textoVacio = "Aún no hay eventos. Crea el primero con \"Nuevo evento\".",
            modifier = Modifier.padding(relleno),
            encabezado = {
                item {
                    Text(
                        "Toca un evento para marcarlo como activo: los cupones nuevos quedarán asociados a él.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        ) { eventos ->
            items(eventos, key = { it.id ?: it.hashCode().toLong() }) { evento ->
                TarjetaEvento(
                    evento = evento,
                    activo = evento.id != null && evento.id == eventoActivo?.id,
                    alSeleccionar = { viewModel.seleccionarActivo(evento) },
                    alEditar = { evento.id?.let { navController.navigate(Rutas.eventoFormulario(it)) } },
                    alEliminar = { porEliminar = evento }
                )
            }
        }
    }

    porEliminar?.let { evento ->
        DialogoConfirmacion(
            titulo = "¿Eliminar evento?",
            texto = "Se eliminará \"${evento.nombre}\". Los prospectos ya captados en él no se borran.",
            textoConfirmar = "Eliminar",
            alConfirmar = {
                viewModel.eliminar(evento)
                porEliminar = null
            },
            alCancelar = { porEliminar = null }
        )
    }
}

@Composable
private fun TarjetaEvento(
    evento: EventoDto,
    activo: Boolean,
    alSeleccionar: () -> Unit,
    alEditar: () -> Unit,
    alEliminar: () -> Unit
) {
    var menuAbierto by remember { mutableStateOf(false) }
    Card(
        onClick = alSeleccionar,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (activo) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            if (activo) 2.dp else 1.dp,
            if (activo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (activo) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Evento activo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                    Text(evento.nombre, style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    "${evento.establecimiento} · ${evento.comuna}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(textoFecha(evento.fecha), style = MaterialTheme.typography.bodySmall)
                    AssistChip(onClick = {}, label = { Text(evento.tipo.etiqueta) })
                    evento.estado?.let { AssistChip(onClick = {}, label = { Text(it.etiqueta) }) }
                }
            }
            Box {
                IconButton(onClick = { menuAbierto = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Opciones de ${evento.nombre}")
                }
                DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                    DropdownMenuItem(
                        text = { Text("Editar") },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = { menuAbierto = false; alEditar() }
                    )
                    DropdownMenuItem(
                        text = { Text("Eliminar") },
                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                        onClick = { menuAbierto = false; alEliminar() }
                    )
                }
            }
        }
    }
}
