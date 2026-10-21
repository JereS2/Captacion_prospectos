package com.example.estudiante.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.viewmodel.EstudianteViewModel

@Composable
fun ActividadActualScreen(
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
        Text("ACTIVIDAD ACTUAL", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        val opcionesActividad = listOf("4° Medio", "Egresado Enseñanza Media", "Otra")
        Column {
            opcionesActividad.forEach { opcion ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = (estado.actividadActual == opcion),
                        onClick = { viewModel.onActividadActualChange(opcion) }
                    )
                    Text(text = opcion)
                }
            }
            estado.errores.actividadActual?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }

        if (estado.actividadActual == "Otra") {
            OutlinedTextField(
                value = estado.otraActividad,
                onValueChange = viewModel::onOtraActividadChange,
                label = { Text("Especifique otra actividad") },
                isError = estado.errores.actividadActual != null,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp)
            )
        }

        OutlinedTextField(
            value = estado.establecimiento,
            onValueChange = viewModel::onEstablecimientoChange,
            label = { Text("Establecimiento") },
            isError = estado.errores.establecimiento != null,
            supportingText = { estado.errores.establecimiento?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estado.comunaEstablecimiento,
            onValueChange = viewModel::onComunaEstablecimientoChange,
            label = { Text("Comuna de tu establecimiento") },
            isError = estado.errores.comunaEstablecimiento != null,
            supportingText = { estado.errores.comunaEstablecimiento?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.padding(8.dp))
        Text("¿En qué jornada te gustaría estudiar?", fontWeight = FontWeight.SemiBold)

        val opcionesJornada = listOf(
            "Diurna - La V: 08.30 a 19.00 hrs",
            "Vespertina - La V: 19.00 a 22.45 S: 08.30 a 16.00 hrs"
        )

        Column {
            opcionesJornada.forEach { jornada ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = (estado.jornada == jornada),
                        onClick = { viewModel.onJornadaChange(jornada) }
                    )
                    Text(text = jornada, modifier = Modifier.padding(end = 8.dp))
                }
            }
            estado.errores.jornada?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(onClick = { navController.popBackStack() }) {
                Text("Atrás")
            }
            Button(onClick = {
                if (viewModel.validarActividadActual()) {
                    navController.navigate(Rutas.SEDES_INTERES)
                }
            }) {
                Text("Continuar")
            }
        }
    }
}