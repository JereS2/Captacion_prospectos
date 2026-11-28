package com.example.estudiante.view

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.viewmodel.EstudianteUIState
import com.example.estudiante.viewmodel.EstudianteViewModel
import com.example.estudiante.viewmodel.FormularioViewModel

@Composable
fun ActividadActualScreen(
    navController: NavController,
    viewModel: EstudianteViewModel
) {
    val estado by viewModel.estado.collectAsState()

    PantallaFormulario(
        paso = 3,
        titulo = "Actividad actual",
        subtitulo = "Queremos saber en qué estás hoy y cuándo te acomoda estudiar.",
        barraInferior = {
            BotonesNavegacion(
                alVolver = { navController.popBackStack() },
                alContinuar = {
                    if (viewModel.validarActividadActual()) {
                        navController.navigate(Rutas.SEDES_INTERES)
                    }
                }
            )
        }
    ) {
        CamposActividadActual(estado, viewModel)
    }
}

// Campos del paso 3 (compartidos con la edición de prospectos del administrador)
@Composable
fun CamposActividadActual(estado: EstudianteUIState, viewModel: FormularioViewModel) {
    SeccionTarjeta(titulo = "¿Qué estás haciendo?", icono = Icons.Outlined.WorkOutline) {
        OpcionesSeleccion(
            opciones = listOf("4° Medio", "Egresado Enseñanza Media", "Otra"),
            seleccionada = estado.actividadActual,
            alSeleccionar = viewModel::onActividadActualChange,
            // El error de "Otra" se muestra en su propio campo
            error = estado.errores.actividadActual.takeIf { estado.actividadActual != "Otra" }
        )

        if (estado.actividadActual == "Otra") {
            CampoTexto(
                valor = estado.otraActividad,
                alCambiar = viewModel::onOtraActividadChange,
                etiqueta = "Especifique otra actividad",
                icono = Icons.Outlined.EditNote,
                error = estado.errores.actividadActual
            )
        }
    }

    SeccionTarjeta(titulo = "Tu establecimiento", icono = Icons.Outlined.School) {
        CampoTexto(
            valor = estado.establecimiento,
            alCambiar = viewModel::onEstablecimientoChange,
            etiqueta = "Establecimiento",
            icono = Icons.Outlined.LocationCity,
            error = estado.errores.establecimiento
        )

        CampoTexto(
            valor = estado.comunaEstablecimiento,
            alCambiar = viewModel::onComunaEstablecimientoChange,
            etiqueta = "Comuna de tu establecimiento",
            icono = Icons.Outlined.Place,
            error = estado.errores.comunaEstablecimiento
        )
    }

    SeccionTarjeta(titulo = "¿En qué jornada te gustaría estudiar?", icono = Icons.Outlined.Schedule) {
        OpcionesSeleccion(
            opciones = listOf(
                "Diurna - La V: 08.30 a 19.00 hrs",
                "Vespertina - La V: 19.00 a 22.45 S: 08.30 a 16.00 hrs"
            ),
            seleccionada = estado.jornada,
            alSeleccionar = viewModel::onJornadaChange,
            error = estado.errores.jornada,
            // Se guarda el texto completo, pero se muestra el horario aparte
            titulo = { it.substringBefore(" - ") },
            detalle = { it.substringAfter(" - ") }
        )
    }
}
