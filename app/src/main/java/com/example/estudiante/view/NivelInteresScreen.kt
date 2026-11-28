package com.example.estudiante.view

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.EmojiPeople
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.model.CatalogoAfirmaciones
import com.example.estudiante.viewmodel.EstudianteUIState
import com.example.estudiante.viewmodel.EstudianteViewModel
import com.example.estudiante.viewmodel.FormularioViewModel

@Composable
fun NivelInteresScreen(
    navController: NavController,
    viewModel: EstudianteViewModel
) {
    val estado by viewModel.estado.collectAsState()

    PantallaFormulario(
        paso = 6,
        titulo = "Nivel de interés",
        subtitulo = "Último paso: cuéntanos qué tan interesado estás.",
        barraInferior = {
            BotonesNavegacion(
                alVolver = { navController.popBackStack() },
                alContinuar = {
                    viewModel.finalizarRegistro {
                        navController.navigate(Rutas.FINAL) {
                            popUpTo(Rutas.AUTORIZACION) { inclusive = true }
                        }
                    }
                },
                textoContinuar = "Finalizar",
                iconoContinuar = Icons.Filled.Check
            )
        }
    ) {
        CamposNivelInteres(estado, viewModel)

        estado.errores.guardado?.let { MensajeError(it) }
    }
}

// Campos del paso 6 (compartidos con la edición de prospectos del administrador)
@Composable
fun CamposNivelInteres(estado: EstudianteUIState, viewModel: FormularioViewModel) {
    val afirmaciones = CatalogoAfirmaciones.textos

    SeccionTarjeta(titulo = "¿Qué tanto te interesa estudiar en Duoc UC?", icono = Icons.AutoMirrored.Outlined.TrendingUp) {
        OpcionesEnFila(
            opciones = listOf("Alto", "Medio", "Bajo"),
            seleccionada = estado.nivelInteres,
            alSeleccionar = viewModel::onNivelInteresChange,
            error = estado.errores.nivelInteres
        )
    }

    SeccionTarjeta(titulo = "¿Con cuál te sientes más identificado?", icono = Icons.Outlined.EmojiPeople) {
        // En el estado se guarda el número de la afirmación (1 a 4), no el texto
        OpcionesSeleccion(
            opciones = afirmaciones,
            seleccionada = estado.afirmacion?.let { afirmaciones.getOrNull(it - 1) } ?: "",
            alSeleccionar = { viewModel.onAfirmacionChange(afirmaciones.indexOf(it) + 1) },
            error = estado.errores.afirmacion
        )
    }
}
