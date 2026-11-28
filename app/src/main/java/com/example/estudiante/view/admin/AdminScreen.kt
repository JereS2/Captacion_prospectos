package com.example.estudiante.view.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.view.SeccionTarjeta
import com.example.estudiante.viewmodel.AdminViewModel

@Composable
fun AdminScreen(navController: NavController, viewModel: AdminViewModel) {
    val eventoActivo by viewModel.eventoActivo.collectAsState()
    val pendientes by viewModel.pendientes.collectAsState()
    val sincronizando by viewModel.sincronizando.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    MostrarMensajes(viewModel.mensajes, snackbar)

    PantallaAdmin(
        titulo = "Administración",
        alVolver = { navController.popBackStack() },
        snackbar = snackbar
    ) { relleno ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(relleno)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SeccionTarjeta(titulo = "Evento activo", icono = Icons.Outlined.EventAvailable) {
                Text(
                    eventoActivo?.nombre ?: "Ninguno: los cupones se guardan sin evento",
                    style = MaterialTheme.typography.bodyLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { navController.navigate(Rutas.EVENTOS) }) {
                        Text(if (eventoActivo == null) "Elegir evento" else "Cambiar")
                    }
                    if (eventoActivo != null) {
                        TextButton(onClick = viewModel::quitarEventoActivo) { Text("Quitar") }
                    }
                }
            }

            SeccionTarjeta(titulo = "Sincronización", icono = Icons.Outlined.CloudSync) {
                Text(
                    when (pendientes) {
                        0 -> "Todos los cupones de este equipo están en el servidor."
                        1 -> "Hay 1 cupón guardado solo en este equipo."
                        else -> "Hay $pendientes cupones guardados solo en este equipo."
                    },
                    style = MaterialTheme.typography.bodyLarge
                )
                Button(
                    onClick = viewModel::sincronizarPendientes,
                    enabled = !sincronizando,
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    if (sincronizando) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Sincronizando...")
                    } else {
                        Text("Sincronizar pendientes")
                    }
                }
            }

            OpcionMenu("Eventos", "Ferias y colegios: crear, editar y elegir el activo", Icons.Outlined.Event) {
                navController.navigate(Rutas.EVENTOS)
            }
            OpcionMenu("Prospectos", "Cupones recibidos por el servidor", Icons.Outlined.People) {
                navController.navigate(Rutas.PROSPECTOS)
            }
            OpcionMenu("Reporte de carreras", "Carreras más elegidas por los interesados", Icons.Outlined.BarChart) {
                navController.navigate(Rutas.REPORTE)
            }
            OpcionMenu("Feriados", "Feriados de Chile para planificar eventos", Icons.Outlined.Celebration) {
                navController.navigate(Rutas.FERIADOS)
            }
        }
    }
}

@Composable
private fun OpcionMenu(titulo: String, detalle: String, icono: ImageVector, alPresionar: () -> Unit) {
    Card(
        onClick = alPresionar,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}
