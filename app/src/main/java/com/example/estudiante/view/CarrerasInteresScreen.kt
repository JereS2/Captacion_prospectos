package com.example.estudiante.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.model.CatalogoCarreras
import com.example.estudiante.viewmodel.EstudianteViewModel
import java.text.Normalizer

// Quita tildes y mayúsculas para buscar: "ingenieria" encuentra "Ingeniería".
private fun String.sinTildes(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase()

@Composable
fun CarrerasInteresScreen(
    navController: NavController,
    viewModel: EstudianteViewModel
) {
    val estado by viewModel.estado.collectAsState()
    var busqueda by rememberSaveable { mutableStateOf("") }

    // estado.carreras guarda los ids en orden de prioridad: la posición 0 es la prioridad 1.
    val seleccionadas = estado.carreras
    val llegoAlMaximo = seleccionadas.size >= CatalogoCarreras.MAXIMO

    // Escuelas con sus carreras, filtradas por lo que se escribe en el buscador.
    val grupos = remember(busqueda) {
        val buscado = busqueda.sinTildes().trim()
        CatalogoCarreras.porEscuela.mapNotNull { (escuela, carreras) ->
            val coinciden = carreras.filter { buscado.isEmpty() || it.nombre.sinTildes().contains(buscado) }
            if (coinciden.isEmpty()) null else escuela to coinciden
        }
    }

    PantallaFormulario(
        paso = 5,
        titulo = "Carreras de interés",
        subtitulo = "Elige hasta ${CatalogoCarreras.MAXIMO} carreras, en orden de prioridad.",
        desplazable = false,
        barraInferior = {
            BotonesNavegacion(
                alVolver = { navController.popBackStack() },
                alContinuar = {
                    if (viewModel.validarCarreras()) {
                        navController.navigate(Rutas.NIVEL_INTERES)
                    }
                }
            )
        }
    ) {
        // Todo va en un solo LazyColumn: así el panel, el buscador y la lista se desplazan juntos.
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ---------- Panel de prioridades ----------
            item(key = "prioridades") {
                SeccionTarjeta(
                    titulo = "Tus prioridades (${seleccionadas.size}/${CatalogoCarreras.MAXIMO})",
                    icono = Icons.Outlined.FormatListNumbered
                ) {
                    if (seleccionadas.isEmpty()) {
                        Text(
                            "La primera que marques será tu prioridad 1. Puedes cambiar el orden con las flechas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
                            IconButton(
                                onClick = { viewModel.onCarreraMover(id, -1) },
                                enabled = indice > 0,
                                modifier = Modifier.size(36.dp)
                            ) { Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Subir prioridad") }
                            IconButton(
                                onClick = { viewModel.onCarreraMover(id, +1) },
                                enabled = indice < seleccionadas.lastIndex,
                                modifier = Modifier.size(36.dp)
                            ) { Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Bajar prioridad") }
                            IconButton(
                                onClick = { viewModel.onCarreraToggle(id) },
                                modifier = Modifier.size(36.dp)
                            ) { Icon(Icons.Default.Close, contentDescription = "Quitar carrera") }
                        }
                    }
                    estado.errores.carreras?.let { MensajeError(it) }
                }
            }

            // ---------- Buscador ----------
            item(key = "buscador") {
                OutlinedTextField(
                    value = busqueda,
                    onValueChange = { busqueda = it },
                    label = { Text("Buscar carrera") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (busqueda.isNotEmpty()) {
                            IconButton(onClick = { busqueda = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Borrar búsqueda")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // ---------- Lista por escuela ----------
            if (grupos.isEmpty()) {
                item(key = "sinResultados") {
                    Text(
                        "No hay carreras que coincidan con tu búsqueda.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            }
            grupos.forEach { (escuela, carreras) ->
                item(key = escuela) {
                    SeccionTarjeta(titulo = escuela, icono = Icons.Outlined.School) {
                        listOf(CatalogoCarreras.PROFESIONALES, CatalogoCarreras.TECNICAS).forEach { tipo ->
                            val deEsteTipo = carreras.filter { it.tipo == tipo }
                            if (deEsteTipo.isNotEmpty()) {
                                Text(
                                    tipo,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                deEsteTipo.forEach { carrera ->
                                    val posicion = seleccionadas.indexOf(carrera.id)
                                    val marcada = posicion >= 0
                                    // Si ya se alcanzó el máximo, las no marcadas se deshabilitan
                                    // (las marcadas siguen activas para poder quitarlas).
                                    OpcionCasilla(
                                        texto = carrera.etiqueta,
                                        marcada = marcada,
                                        alCambiar = { viewModel.onCarreraToggle(carrera.id) },
                                        habilitada = !llegoAlMaximo || marcada,
                                        extra = if (marcada) {
                                            { NumeroPrioridad(posicion + 1, Modifier.padding(end = 8.dp)) }
                                        } else null
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Círculo con el número de prioridad
@Composable
private fun NumeroPrioridad(numero: Int, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(28.dp)
            .background(MaterialTheme.colorScheme.primary, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "$numero",
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}
