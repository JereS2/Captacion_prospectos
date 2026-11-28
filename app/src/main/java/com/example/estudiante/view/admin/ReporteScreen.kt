package com.example.estudiante.view.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.estudiante.remote.dto.CarreraReporteDto
import com.example.estudiante.viewmodel.ReporteViewModel

@Composable
fun ReporteScreen(navController: NavController, viewModel: ReporteViewModel) {
    val estado by viewModel.estado.collectAsState()
    val refrescando by viewModel.refrescando.collectAsState()
    val filtro by viewModel.filtroEventoId.collectAsState()
    val eventos by viewModel.eventos.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    PantallaAdmin(titulo = "Carreras más elegidas", alVolver = { navController.popBackStack() }, snackbar = snackbar) { relleno ->
        ListaConEstados(
            estado = estado,
            refrescando = refrescando,
            alRefrescar = viewModel::cargar,
            textoVacio = "Todavía no hay cupones para calcular el reporte.",
            modifier = Modifier.padding(relleno),
            encabezado = {
                item {
                    FiltroEvento(eventos, filtro, viewModel::cambiarFiltro, Modifier.fillMaxWidth())
                }
                item {
                    Text(
                        "La barra muestra cuántos interesados eligieron cada carrera en cualquiera de sus 3 prioridades.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        ) { filas ->
            // La barra más larga es la carrera más elegida
            val maximo = filas.maxOf { it.total }.coerceAtLeast(1)
            itemsIndexed(filas, key = { _, fila -> fila.carrera }) { posicion, fila ->
                FilaReporte(posicion + 1, fila, maximo)
            }
        }
    }
}

@Composable
private fun FilaReporte(posicion: Int, fila: CarreraReporteDto, maximo: Long) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "$posicion. ${fila.carrera}",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${fila.total}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
            LinearProgressIndicator(
                progress = { fila.total.toFloat() / maximo },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {}
            )
            Text(
                if (fila.primeraOpcion == 1L) "1 la eligió como primera opción"
                else "${fila.primeraOpcion} la eligieron como primera opción",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
