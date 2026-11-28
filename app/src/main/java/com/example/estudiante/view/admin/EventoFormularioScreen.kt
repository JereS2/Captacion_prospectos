package com.example.estudiante.view.admin

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.estudiante.remote.dto.EstadoEvento
import com.example.estudiante.remote.dto.TipoEvento
import com.example.estudiante.view.CampoTexto
import com.example.estudiante.view.OpcionesEnFila
import com.example.estudiante.view.OpcionesSeleccion
import com.example.estudiante.view.SeccionTarjeta
import com.example.estudiante.viewmodel.EventoFormularioViewModel

@Composable
fun EventoFormularioScreen(navController: NavController, viewModel: EventoFormularioViewModel) {
    val carga by viewModel.carga.collectAsState()
    val formulario by viewModel.formulario.collectAsState()
    val guardando by viewModel.guardando.collectAsState()
    val feriado by viewModel.feriado.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    MostrarMensajes(viewModel.mensajes, snackbar)

    PantallaAdmin(
        titulo = if (viewModel.esNuevo) "Nuevo evento" else "Editar evento",
        alVolver = { navController.popBackStack() },
        snackbar = snackbar,
        barraInferior = {
            Surface(shadowElevation = 8.dp) {
                Box(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    BotonGuardar(guardando = guardando) {
                        viewModel.guardar { mensaje -> navController.volverConMensaje(mensaje) }
                    }
                }
            }
        }
    ) { relleno ->
        ContenidoConEstado(carga, alReintentar = viewModel::cargar, relleno = relleno) {
            SeccionTarjeta(titulo = "Datos del evento", icono = Icons.Outlined.Event) {
                CampoTexto(
                    valor = formulario.nombre,
                    alCambiar = viewModel::onNombreChange,
                    etiqueta = "Nombre (ej: Feria Vocacional 2026)",
                    icono = Icons.Outlined.Badge,
                    error = formulario.errores.nombre
                )
                CampoTexto(
                    valor = formulario.establecimiento,
                    alCambiar = viewModel::onEstablecimientoChange,
                    etiqueta = "Establecimiento o lugar",
                    icono = Icons.Outlined.School,
                    error = formulario.errores.establecimiento
                )
                CampoTexto(
                    valor = formulario.comuna,
                    alCambiar = viewModel::onComunaChange,
                    etiqueta = "Comuna",
                    icono = Icons.Outlined.Home,
                    error = formulario.errores.comuna
                )
                CampoFecha(
                    fecha = formulario.fecha,
                    alCambiar = viewModel::onFechaChange,
                    etiqueta = "Fecha",
                    icono = Icons.Outlined.Event,
                    error = formulario.errores.fecha
                )
                feriado?.let { AvisoFeriado(it.nombre) }
            }

            SeccionTarjeta(titulo = "Tipo", icono = Icons.Outlined.Category) {
                OpcionesEnFila(
                    opciones = TipoEvento.entries.map { it.etiqueta },
                    seleccionada = formulario.tipo?.etiqueta.orEmpty(),
                    alSeleccionar = { etiqueta -> viewModel.onTipoChange(TipoEvento.entries.first { it.etiqueta == etiqueta }) },
                    error = formulario.errores.tipo
                )
            }

            SeccionTarjeta(titulo = "Estado", icono = Icons.Outlined.Flag) {
                OpcionesSeleccion(
                    opciones = EstadoEvento.entries.map { it.etiqueta },
                    seleccionada = formulario.estado.etiqueta,
                    alSeleccionar = { etiqueta -> viewModel.onEstadoChange(EstadoEvento.entries.first { it.etiqueta == etiqueta }) },
                    error = null
                )
            }
        }
    }
}

/** Aviso (no bloquea el guardado) cuando la fecha del evento cae en un feriado. */
@Composable
private fun AvisoFeriado(nombre: String) {
    AssistChip(
        onClick = {},
        label = { Text("Es feriado: $nombre") },
        leadingIcon = { Icon(Icons.Outlined.WarningAmber, contentDescription = null, modifier = Modifier.size(18.dp)) },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            labelColor = MaterialTheme.colorScheme.onTertiaryContainer,
            leadingIconContentColor = MaterialTheme.colorScheme.onTertiaryContainer
        ),
        border = null
    )
}

/** Botón principal de los formularios de administración, con indicador mientras se guarda. */
@Composable
fun BotonGuardar(guardando: Boolean, texto: String = "Guardar", alGuardar: () -> Unit) {
    Button(
        onClick = alGuardar,
        enabled = !guardando,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) {
        if (guardando) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(12.dp))
            Text("Guardando...")
        } else {
            Text(texto)
        }
    }
}
