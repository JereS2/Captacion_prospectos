package com.example.estudiante.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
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

    PantallaFormulario(
        paso = 1,
        titulo = "¡Hola!",
        subtitulo = "Antes de comenzar, necesitamos tu autorización para usar tus datos.",
        // Acceso del personal de Duoc: eventos, sincronización y reportes
        accion = {
            IconButton(onClick = { navController.navigate(Rutas.ADMIN) }) {
                Icon(
                    Icons.Outlined.Settings,
                    contentDescription = "Administración",
                    tint = Color.White.copy(alpha = 0.7f)
                )
            }
        },
        barraInferior = {
            BotonContinuar(
                alContinuar = { navController.navigate(Rutas.DATOS_PERSONALES) },
                modifier = Modifier.fillMaxWidth(),
                habilitado = estado.autorizo // El botón solo se activa si marca la casilla
            )
        }
    ) {
        SeccionTarjeta(titulo = "Protección de tus datos", icono = Icons.Outlined.Shield) {
            Text(
                "Los datos e información que nos compartes se mantendrán bajo reserva conforme a lo estipulado en la Ley N°19.628, resguardando la confidencialidad, siendo utilizados por Duoc UC solo para efectos de mantener contacto.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable { uriHandler.openUri("https://www.duoc.cl/consentimiento-informado") }
                    .padding(vertical = 6.dp)
            ) {
                Text(
                    "Más información en duoc.cl/consentimiento-informado",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Toda la tarjeta es tocable, no solo la casilla
        Surface(
            shape = MaterialTheme.shapes.large,
            color = if (estado.autorizo) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                if (estado.autorizo) 2.dp else 1.dp,
                if (estado.autorizo) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .toggleable(
                    value = estado.autorizo,
                    onValueChange = viewModel::onAutorizoChange,
                    role = Role.Checkbox
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(12.dp)
            ) {
                Checkbox(checked = estado.autorizo, onCheckedChange = null, modifier = Modifier.padding(8.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Sí, autorizo", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Acepto el uso de mis datos para fines de contacto.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
