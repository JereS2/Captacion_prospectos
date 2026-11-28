package com.example.estudiante.view

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Place
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.model.CatalogoSedes
import com.example.estudiante.viewmodel.EstudianteUIState
import com.example.estudiante.viewmodel.EstudianteViewModel
import com.example.estudiante.viewmodel.FormularioViewModel

@Composable
fun SedesInteresScreen(
    navController: NavController,
    viewModel: EstudianteViewModel
) {
    val estado by viewModel.estado.collectAsState()

    PantallaFormulario(
        paso = 4,
        titulo = "Sedes de interés",
        subtitulo = "Puedes marcar más de una. Seleccionadas: ${estado.sedes.size}",
        barraInferior = {
            BotonesNavegacion(
                alVolver = { navController.popBackStack() },
                alContinuar = {
                    if (viewModel.validarSedes()) {
                        navController.navigate(Rutas.CARRERAS_INTERES)
                    }
                }
            )
        }
    ) {
        CamposSedes(estado, viewModel)
    }
}

// Campos del paso 4 (compartidos con la edición de prospectos del administrador)
@Composable
fun CamposSedes(estado: EstudianteUIState, viewModel: FormularioViewModel) {
    estado.errores.sedes?.let { MensajeError(it) }

    // Una tarjeta por región, con sus sedes como casillas (igual que en el cupón).
    CatalogoSedes.porRegion.forEach { (region, sedes) ->
        SeccionTarjeta(titulo = region, icono = Icons.Outlined.Place) {
            sedes.forEach { sede ->
                OpcionCasilla(
                    texto = sede.etiqueta,
                    marcada = sede.nombre in estado.sedes,
                    alCambiar = { viewModel.onSedeChange(sede.nombre) }
                )
            }
        }
    }
}
