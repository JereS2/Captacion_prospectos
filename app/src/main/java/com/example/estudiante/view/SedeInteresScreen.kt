package com.example.estudiante.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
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
import com.example.estudiante.model.CatalogoSedes
import com.example.estudiante.viewmodel.EstudianteViewModel

@Composable
fun SedesInteresScreen(
    navController: NavController,
    viewModel: EstudianteViewModel
) {
    val estado by viewModel.estado.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        Arrangement.spacedBy(4.dp)
    ) {
        Text("SEDES DE INTERÉS", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "Selecciona tu sede de interés. Puedes marcar más de una. Seleccionadas: ${estado.sedes.size}",
            style = MaterialTheme.typography.bodyMedium
        )

        // Un bloque por región, con sus sedes como casillas (igual que en el cupón).
        CatalogoSedes.porRegion.forEach { (region, sedes) ->
            Text(
                region,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 12.dp)
            )
            sedes.forEach { sede ->
                val marcada = sede.nombre in estado.sedes
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)          // zona táctil cómoda
                        .toggleable(
                            value = marcada,
                            onValueChange = { viewModel.onSedeChange(sede.nombre) },
                            role = Role.Checkbox
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // onCheckedChange = null: el toque lo maneja toda la fila (toggleable).
                    Checkbox(checked = marcada, onCheckedChange = null)
                    Spacer(Modifier.width(12.dp))
                    Text(sede.etiqueta)
                }
            }
        }

        estado.errores.sedes?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(onClick = { navController.popBackStack() }) {
                Text("Atrás")
            }
            Button(onClick = {
                if (viewModel.validarSedes()) {
                    navController.navigate(Rutas.CARRERAS_INTERES)
                }
            }) {
                Text("Continuar")
            }
        }
    }
}