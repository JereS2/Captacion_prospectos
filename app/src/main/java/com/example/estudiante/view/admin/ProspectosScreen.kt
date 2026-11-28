package com.example.estudiante.view.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.remote.dto.ProspectoDto
import com.example.estudiante.viewmodel.ProspectosViewModel
import com.example.estudiante.viewmodel.datosOrNull

@Composable
fun ProspectosScreen(navController: NavController, entrada: NavBackStackEntry, viewModel: ProspectosViewModel) {
    val estado by viewModel.estado.collectAsState()
    val refrescando by viewModel.refrescando.collectAsState()
    val filtro by viewModel.filtroEventoId.collectAsState()
    val eventos by viewModel.eventos.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    MostrarMensajes(viewModel.mensajes, snackbar)
    MensajeAlVolver(entrada, snackbar)
    LaunchedEffect(Unit) { viewModel.cargar() }

    PantallaAdmin(titulo = "Prospectos", alVolver = { navController.popBackStack() }, snackbar = snackbar) { relleno ->
        ListaConEstados(
            estado = estado,
            refrescando = refrescando,
            alRefrescar = viewModel::cargar,
            textoVacio = if (filtro == null) "El servidor aún no tiene prospectos."
                else "No hay prospectos en este evento.",
            modifier = Modifier.padding(relleno),
            encabezado = {
                item {
                    FiltroEvento(
                        eventos = eventos,
                        seleccionado = filtro,
                        alSeleccionar = viewModel::cambiarFiltro,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                estado.datosOrNull()?.takeIf { it.isNotEmpty() }?.let { lista ->
                    item {
                        Text(
                            if (lista.size == 1) "1 prospecto" else "${lista.size} prospectos",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        ) { prospectos ->
            items(prospectos, key = { it.id ?: it.rut }) { prospecto ->
                TarjetaProspecto(prospecto) {
                    prospecto.id?.let { navController.navigate(Rutas.prospectoDetalle(it)) }
                }
            }
        }
    }
}

@Composable
private fun TarjetaProspecto(prospecto: ProspectoDto, alPresionar: () -> Unit) {
    Card(
        onClick = alPresionar,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(nombreCompleto(prospecto), style = MaterialTheme.typography.titleMedium)
                Text(
                    "${prospecto.rut} · ${prospecto.comuna}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                prospecto.carreras.firstOrNull()?.let {
                    Text(
                        "1ª opción: $it",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            AssistChip(onClick = alPresionar, label = { Text(prospecto.nivelInteres) })
        }
    }
}

fun nombreCompleto(p: ProspectoDto): String =
    listOfNotNull(p.nombre, p.apellidoPaterno, p.apellidoMaterno).joinToString(" ")
