package com.example.estudiante.view.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.estudiante.model.CatalogoCarreras
import com.example.estudiante.view.CamposActividadActual
import com.example.estudiante.view.CamposDatosPersonales
import com.example.estudiante.view.CamposNivelInteres
import com.example.estudiante.view.CamposSedes
import com.example.estudiante.view.MensajeError
import com.example.estudiante.view.NumeroPrioridad
import com.example.estudiante.view.SeccionTarjeta
import com.example.estudiante.view.sinTildes
import com.example.estudiante.viewmodel.EstudianteUIState
import com.example.estudiante.viewmodel.ProspectoEditarViewModel

/** Edición de un prospecto con los mismos campos y validaciones que los pasos del kiosco. */
@Composable
fun ProspectoEditarScreen(navController: NavController, viewModel: ProspectoEditarViewModel) {
    val carga by viewModel.carga.collectAsState()
    val estado by viewModel.estado.collectAsState()
    val guardando by viewModel.guardando.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    MostrarMensajes(viewModel.mensajes, snackbar)

    PantallaAdmin(
        titulo = "Editar prospecto",
        alVolver = { navController.popBackStack() },
        snackbar = snackbar,
        barraInferior = {
            Surface(shadowElevation = 8.dp) {
                Box(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    BotonGuardar(guardando = guardando, texto = "Guardar cambios") {
                        viewModel.guardar { navController.volverConMensaje("CAMBIOS GUARDADOS") }
                    }
                }
            }
        }
    ) { relleno ->
        ContenidoConEstado(carga, alReintentar = viewModel::cargar, relleno = relleno) {
            CamposDatosPersonales(estado, viewModel)
            CamposActividadActual(estado, viewModel)
            CamposCarreras(estado, viewModel)
            CamposSedes(estado, viewModel)
            CamposNivelInteres(estado, viewModel)
        }
    }
}

// Versión compacta del paso 5: prioridades con flechas y un buscador en diálogo para agregar.
@Composable
private fun CamposCarreras(estado: EstudianteUIState, viewModel: ProspectoEditarViewModel) {
    var agregando by remember { mutableStateOf(false) }
    val seleccionadas = estado.carreras

    SeccionTarjeta(
        titulo = "Carreras (${seleccionadas.size}/${CatalogoCarreras.MAXIMO})",
        icono = Icons.Outlined.FormatListNumbered
    ) {
        seleccionadas.forEachIndexed { indice, id ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                NumeroPrioridad(indice + 1)
                Spacer(Modifier.width(12.dp))
                Text(
                    CatalogoCarreras.porId[id]?.etiqueta ?: id,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium
                )
                IconButton(onClick = { viewModel.onCarreraMover(id, -1) }, enabled = indice > 0, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Subir prioridad")
                }
                IconButton(onClick = { viewModel.onCarreraMover(id, +1) }, enabled = indice < seleccionadas.lastIndex, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Bajar prioridad")
                }
                IconButton(onClick = { viewModel.onCarreraToggle(id) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Quitar carrera")
                }
            }
        }
        if (seleccionadas.size < CatalogoCarreras.MAXIMO) {
            TextButton(onClick = { agregando = true }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Agregar carrera")
            }
        }
        estado.errores.carreras?.let { MensajeError(it) }
    }

    if (agregando) {
        DialogoAgregarCarrera(
            yaElegidas = seleccionadas,
            alElegir = { id ->
                viewModel.onCarreraToggle(id)
                agregando = false
            },
            alCerrar = { agregando = false }
        )
    }
}

@Composable
private fun DialogoAgregarCarrera(yaElegidas: List<String>, alElegir: (String) -> Unit, alCerrar: () -> Unit) {
    var busqueda by remember { mutableStateOf("") }
    val disponibles = remember(busqueda, yaElegidas) {
        val buscado = busqueda.sinTildes().trim()
        CatalogoCarreras.todas.filter {
            it.id !in yaElegidas && (buscado.isEmpty() || it.etiqueta.sinTildes().contains(buscado))
        }
    }
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Agregar carrera") },
        text = {
            Column {
                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    label = { Text("Buscar carrera") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(Modifier.heightIn(max = 360.dp).padding(top = 8.dp)) {
                    items(disponibles, key = { it.id }) { carrera ->
                        Text(
                            carrera.etiqueta,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { alElegir(carrera.id) }
                                .padding(vertical = 12.dp)
                        )
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } }
    )
}
