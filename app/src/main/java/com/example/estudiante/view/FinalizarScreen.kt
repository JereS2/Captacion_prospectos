package com.example.estudiante.view

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.ui.theme.AcentoEncabezado
import com.example.estudiante.ui.theme.EncabezadoFin
import com.example.estudiante.ui.theme.EncabezadoInicio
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

    // Pantalla completa con el mismo degradado del encabezado
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(EncabezadoInicio, EncabezadoFin)))
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(112.dp)
                .background(Color.White.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(80.dp)
                    .background(AcentoEncabezado, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = EncabezadoInicio,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        Text(
            "¡Gracias por responder!",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Tus respuestas fueron registradas.",
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(40.dp))
        Text(
            "Volviendo al inicio en $segundos s...",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        // Barra que se vacía junto con la cuenta regresiva
        LinearProgressIndicator(
            progress = { segundos.toFloat() / SEGUNDOS_ESPERA },
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .height(6.dp),
            color = AcentoEncabezado,
            trackColor = Color.White.copy(alpha = 0.2f),
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { volverAlInicio() },
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = EncabezadoInicio
            ),
            modifier = Modifier.height(52.dp)
        ) {
            Text("Nuevo registro")
        }
    }
}
