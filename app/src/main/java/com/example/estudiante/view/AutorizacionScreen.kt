package com.example.estudiante.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.viewmodel.EstudianteViewModel

@Composable
fun AutorizacionScreen(
    navController: NavController,
    viewModel: EstudianteViewModel
) {
    val estado by viewModel.estado.collectAsState()

    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "Los datos e información que nos compartes se mantendrán bajo reserva conforme a lo estipulado en la Ley N°19.628, resguardando la confidencialidad, siendo utilizados por Duoc UC solo para efectos de mantener contacto.",
            Modifier.padding(bottom = 16.dp),
            style = MaterialTheme.typography.bodyLarge
        )
        Text(
            "Para más información visita www.duoc.cl/consentimiento-informado",
            Modifier
                .padding(bottom = 24.dp)
                .clickable{uriHandler.openUri("https://www.duoc.cl/consentimiento-informado")},
            color = MaterialTheme.colorScheme.primary
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 32.dp)
        ) {
            Checkbox(
                checked = estado.autorizo,
                onCheckedChange = viewModel::onAutorizoChange
            )
            Spacer(Modifier.width(8.dp))
            Text("Sí, autorizo", style = MaterialTheme.typography.titleMedium)
        }

        Button(
            onClick = { navController.navigate(Rutas.DATOS_PERSONALES) },
            modifier = Modifier.fillMaxWidth(),
            enabled = estado.autorizo // El botón solo se activa si marca la casilla
        ) {
            Text("Continuar")
        }
    }
}