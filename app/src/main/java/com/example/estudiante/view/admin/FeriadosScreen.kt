package com.example.estudiante.view.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.estudiante.data.external.Feriado
import com.example.estudiante.viewmodel.FeriadosViewModel
import com.example.estudiante.viewmodel.datosOrNull
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoFeriado = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale.forLanguageTag("es-CL"))

@Composable
fun FeriadosScreen(navController: NavController, viewModel: FeriadosViewModel) {
    val estado by viewModel.estado.collectAsState()
    val refrescando by viewModel.refrescando.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    PantallaAdmin(
        titulo = "Feriados ${viewModel.anio}",
        alVolver = { navController.popBackStack() },
        snackbar = snackbar
    ) { relleno ->
        ListaConEstados(
            estado = estado,
            refrescando = refrescando,
            alRefrescar = { viewModel.cargar(forzar = true) },
            textoVacio = "No hay feriados informados para ${viewModel.anio}.",
            modifier = Modifier.padding(relleno),
            encabezado = {
                item {
                    Text(
                        "Feriados de Chile según date.nager.at. Úsalos para no programar ferias o charlas en días sin clases.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                estado.datosOrNull()?.let { feriados ->
                    item { ResumenProximo(viewModel, feriados) }
                }
            }
        ) { feriados ->
            items(feriados, key = { it.fecha.toString() + it.nombre }) { feriado ->
                TarjetaFeriado(
                    feriado = feriado,
                    pasado = viewModel.yaPaso(feriado),
                    hoy = viewModel.esHoy(feriado)
                )
            }
        }
    }
}

@Composable
private fun ResumenProximo(viewModel: FeriadosViewModel, feriados: List<Feriado>) {
    val proximo = viewModel.proximo(feriados)
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Celebration, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.width(12.dp))
            Column {
                if (proximo == null) {
                    Text("Ya pasaron todos los feriados de ${viewModel.anio}", style = MaterialTheme.typography.titleSmall)
                } else {
                    val dias = viewModel.diasHasta(proximo)
                    Text(
                        when (dias) {
                            0L -> "Hoy es feriado"
                            1L -> "Próximo feriado: mañana"
                            else -> "Próximo feriado: en $dias días"
                        },
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        "${proximo.nombre} · ${proximo.fecha.format(formatoFeriado)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaFeriado(feriado: Feriado, pasado: Boolean, hoy: Boolean) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (pasado) 0.dp else 1.dp),
        // Los feriados que ya pasaron se ven atenuados
        modifier = Modifier.fillMaxWidth().alpha(if (pasado) 0.55f else 1f)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    feriado.fecha.format(formatoFeriado).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(feriado.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                if (!feriado.nacional) {
                    Text(
                        "Feriado regional",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            SuggestionChip(
                onClick = {},
                label = { Text(if (hoy) "Hoy" else if (pasado) "Pasado" else "Próximo") }
            )
        }
    }
}
