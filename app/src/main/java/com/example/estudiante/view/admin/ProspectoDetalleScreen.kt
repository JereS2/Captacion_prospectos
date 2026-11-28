package com.example.estudiante.view.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.model.CatalogoAfirmaciones
import com.example.estudiante.remote.dto.ProspectoDto
import com.example.estudiante.view.NumeroPrioridad
import com.example.estudiante.view.SeccionTarjeta
import com.example.estudiante.viewmodel.ProspectoDetalleViewModel
import com.example.estudiante.viewmodel.UiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun ProspectoDetalleScreen(navController: NavController, entrada: NavBackStackEntry, viewModel: ProspectoDetalleViewModel) {
    val estado by viewModel.estado.collectAsState()
    val eliminando by viewModel.eliminando.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var confirmarEliminar by remember { mutableStateOf(false) }

    MostrarMensajes(viewModel.mensajes, snackbar)
    MensajeAlVolver(entrada, snackbar)
    LaunchedEffect(Unit) { viewModel.cargar() }

    val prospecto = (estado as? UiState.Success)?.datos

    PantallaAdmin(
        titulo = "Prospecto",
        alVolver = { navController.popBackStack() },
        snackbar = snackbar,
        acciones = {
            if (prospecto?.id != null) {
                IconButton(onClick = { navController.navigate(Rutas.prospectoEditar(prospecto.id)) }) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Editar")
                }
                IconButton(onClick = { confirmarEliminar = true }, enabled = !eliminando) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Eliminar")
                }
            }
        }
    ) { relleno ->
        ContenidoConEstado(estado, alReintentar = viewModel::cargar, relleno = relleno) { p ->
            DetalleProspecto(p)
        }
    }

    if (confirmarEliminar && prospecto != null) {
        DialogoConfirmacion(
            titulo = "¿Eliminar prospecto?",
            texto = "Se eliminará del servidor el cupón de ${nombreCompleto(prospecto)} (${prospecto.rut}). Esta acción no se puede deshacer.",
            textoConfirmar = "Eliminar",
            alConfirmar = {
                confirmarEliminar = false
                viewModel.eliminar { navController.volverConMensaje("PROSPECTO ELIMINADO") }
            },
            alCancelar = { confirmarEliminar = false }
        )
    }
}

@Composable
private fun DetalleProspecto(p: ProspectoDto) {
    SeccionTarjeta(titulo = nombreCompleto(p), icono = Icons.Outlined.Person) {
        Dato("RUT", p.rut)
        Dato("Fecha de nacimiento", textoFecha(p.fechaNacimiento))
        Dato("Género", p.genero)
    }
    SeccionTarjeta(titulo = "Contacto", icono = Icons.Outlined.ContactPhone) {
        Dato("Comuna", p.comuna)
        Dato("Celular", p.celular)
        Dato("E-mail", p.email)
    }
    SeccionTarjeta(titulo = "Actividad actual", icono = Icons.Outlined.WorkOutline) {
        Dato("Actividad", p.otraActividad?.let { "${p.actividadActual}: $it" } ?: p.actividadActual)
        Dato("Establecimiento", "${p.establecimiento} (${p.comunaEstablecimiento})")
        Dato("Jornada", p.jornada.substringBefore(" - "))
    }
    SeccionTarjeta(titulo = "Intereses", icono = Icons.Outlined.Favorite) {
        Dato("Sedes", p.sedes.joinToString(", "))
        Text("Carreras", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        p.carreras.forEachIndexed { i, carrera ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                NumeroPrioridad(i + 1)
                Spacer(Modifier.width(12.dp))
                Text(carrera, style = MaterialTheme.typography.bodyLarge)
            }
        }
        Dato("Nivel de interés", p.nivelInteres)
        Dato("Se identifica con", CatalogoAfirmaciones.textos.getOrNull(p.afirmacion - 1) ?: "Afirmación ${p.afirmacion}")
    }
    SeccionTarjeta(titulo = "Captación", icono = Icons.Outlined.Event) {
        Dato("Evento", p.eventoId?.let { "Evento #$it" } ?: "Sin evento")
        p.fechaCaptura?.let { Dato("Fecha de captura", textoInstante(it)) }
        p.updatedAt?.let { Dato("Última modificación", textoInstante(it)) }
    }
}

@Composable
private fun Dato(etiqueta: String, valor: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyLarge)
    }
}

private val formatoInstante = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

private fun textoInstante(iso: String): String =
    runCatching { Instant.parse(iso).atZone(ZoneId.systemDefault()).format(formatoInstante) }.getOrDefault(iso)
