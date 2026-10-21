package com.example.estudiante.view

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.viewmodel.EstudianteViewModel
import kotlinx.coroutines.delay

// Segundos que se muestra el agradecimiento antes de volver solo al inicio.
private const val SEGUNDOS_ESPERA = 5

@Composable
fun FinalizarScreen(
    navController: NavController,
    viewModel: EstudianteViewModel
) {
    var segundos by remember { mutableIntStateOf(SEGUNDOS_ESPERA) }

    // Vuelve a la primera pantalla y borra esta del historial.
    // launchSingleTop evita que se abra dos veces si se presiona el botón justo cuando termina el conteo.
    fun volverAlInicio() {
        navController.navigate(Rutas.AUTORIZACION) {
            popUpTo(Rutas.FINAL) { inclusive = true }
            launchSingleTop = true
        }
    }

    // El botón Atrás del celular no hace nada aquí: así el siguiente interesado
    // no puede volver a ver el formulario del anterior.
    BackHandler(enabled = true) { }

    LaunchedEffect(Unit) {
        // Se limpian los datos apenas aparece el agradecimiento (esta pantalla no los muestra).
        viewModel.reiniciarFormulario()
        while (segundos > 0) {
            delay(1000)
            segundos--
        }
        volverAlInicio()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(96.dp)
        )
        Spacer(Modifier.height(24.dp))
        Text(
            "¡Gracias por responder!",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Tus respuestas fueron registradas.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))
        Text(
            "Volviendo al inicio en $segundos s...",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = { volverAlInicio() }) {
            Text("Nuevo registro")
        }
    }
}