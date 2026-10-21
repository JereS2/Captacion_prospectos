package com.example.estudiante.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.model.Carrera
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

    // No lleva verticalScroll: la lista (LazyColumn) ya se desplaza sola.
    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        Arrangement.spacedBy(8.dp)
    ) {
        Text("CARRERAS DE INTERÉS", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "Selecciona hasta ${CatalogoCarreras.MAXIMO} carreras de tu interés, marcando del 1 al ${CatalogoCarreras.MAXIMO} tus prioridades.",
            style = MaterialTheme.typography.bodyMedium
        )

        // ---------- Panel de prioridades ----------
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp)) {
                Text(
                    "Tus prioridades (${seleccionadas.size}/${CatalogoCarreras.MAXIMO})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (seleccionadas.isEmpty()) {
                    Text(
                        "La primera que marques será tu prioridad 1. Puedes cambiar el orden con las flechas.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                seleccionadas.forEachIndexed { indice, id ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Badge { Text("${indice + 1}") }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            CatalogoCarreras.porId[id]?.etiqueta ?: id,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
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
            }
        }

        estado.errores.carreras?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        // ---------- Buscador ----------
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
            modifier = Modifier.fillMaxWidth()
        )

        // ---------- Lista por escuela ----------
        LazyColumn(Modifier.weight(1f)) {
            if (grupos.isEmpty()) {
                item { Text("No hay carreras que coincidan con tu búsqueda.", Modifier.padding(vertical = 16.dp)) }
            }
            grupos.forEach { (escuela, carreras) ->
                item(key = escuela) {
                    Text(
                        escuela,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
                    )
                }
                listOf(CatalogoCarreras.PROFESIONALES, CatalogoCarreras.TECNICAS).forEach { tipo ->
                    val deEsteTipo = carreras.filter { it.tipo == tipo }
                    if (deEsteTipo.isNotEmpty()) {
                        item(key = "$escuela|$tipo") {
                            Text(
                                tipo,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        items(deEsteTipo, key = { it.id }) { carrera ->
                            val posicion = seleccionadas.indexOf(carrera.id)
                            FilaCarrera(
                                carrera = carrera,
                                prioridad = if (posicion >= 0) posicion + 1 else null,
                                habilitada = !llegoAlMaximo,
                                onClick = { viewModel.onCarreraToggle(carrera.id) }
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(onClick = { navController.popBackStack() }) {
                Text("Atrás")
            }
            Button(onClick = {
                if (viewModel.validarCarreras()) {
                    navController.navigate(Rutas.NIVEL_INTERES)
                }
            }) {
                Text("Continuar")
            }
        }
    }
}

/**
 * Una carrera de la lista. Si ya se alcanzó el máximo, las no marcadas se ven deshabilitadas
 * (las marcadas siguen activas para poder quitarlas).
 */
@Composable
private fun FilaCarrera(
    carrera: Carrera,
    prioridad: Int?,
    habilitada: Boolean,
    onClick: () -> Unit
) {
    val marcada = prioridad != null
    val activa = habilitada || marcada

    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = marcada,
                enabled = activa,
                onValueChange = { onClick() },
                role = Role.Checkbox
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = marcada, onCheckedChange = null, enabled = activa)
        Spacer(Modifier.width(12.dp))
        Text(
            carrera.etiqueta,
            modifier = Modifier.weight(1f),
            color = if (activa) Color.Unspecified else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        )
        if (prioridad != null) {
            Badge { Text("$prioridad") }
            Spacer(Modifier.width(8.dp))
        }
    }
}