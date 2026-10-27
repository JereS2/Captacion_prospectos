package com.example.estudiante.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.model.CatalogoAfirmaciones
import com.example.estudiante.viewmodel.EstudianteViewModel

@Composable
fun NivelInteresScreen(
    navController: NavController,
    viewModel: EstudianteViewModel
) {
    val estado by viewModel.estado.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        Arrangement.spacedBy(12.dp)
    ) {
        // ---------- Nivel de interés ----------
        Text("NIVEL DE INTERÉS", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Marca tu nivel de interés por estudiar en Duoc UC", fontWeight = FontWeight.SemiBold)

        val opcionesNivel = listOf("Alto", "Medio", "Bajo")
        Column(Modifier.selectableGroup()) {
            opcionesNivel.forEach { nivel ->
                OpcionRadio(
                    texto = nivel,
                    seleccionada = estado.nivelInteres == nivel,
                    onClick = { viewModel.onNivelInteresChange(nivel) }
                )
            }
            estado.errores.nivelInteres?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }

        Spacer(Modifier.height(8.dp))

        // ---------- Afirmaciones ----------
        Text("¿Con cuál te sientes más identificado?", fontWeight = FontWeight.SemiBold)
        Text("De las siguientes afirmaciones, elige una.", style = MaterialTheme.typography.bodyMedium)

        Column(Modifier.selectableGroup()) {
            CatalogoAfirmaciones.textos.forEachIndexed { indice, texto ->
                val numero = indice + 1      // lo que se guarda en el estado: 1 a 4
                OpcionRadio(
                    texto = texto,
                    seleccionada = estado.afirmacion == numero,
                    onClick = { viewModel.onAfirmacionChange(numero) }
                )
            }
            estado.errores.afirmacion?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }

        estado.errores.guardado?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(onClick = { navController.popBackStack() }) {
                Text("Atrás")
            }
            Button(onClick = {
                viewModel.finalizarRegistro {
                    navController.navigate(Rutas.FINAL) {
                        popUpTo(Rutas.AUTORIZACION) { inclusive = true }
                    }
                }
            }) {
                Text("Finalizar")
            }
        }
    }
}

/**
 * Una opción con RadioButton. Toda la fila es táctil y el texto puede ocupar varias líneas
 * (necesario para las afirmaciones, que son largas).
 */
@Composable
private fun OpcionRadio(
    texto: String,
    seleccionada: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(
                selected = seleccionada,
                onClick = onClick,
                role = Role.RadioButton
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = seleccionada, onClick = null)   // el toque lo maneja la fila
        Spacer(Modifier.width(12.dp))
        Text(texto, Modifier.weight(1f))
    }
}