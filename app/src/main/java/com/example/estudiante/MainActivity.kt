package com.example.estudiante

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.estudiante.model.AppDatabase
import com.example.estudiante.repository.EstudianteRepository
import com.example.estudiante.ui.theme.EstudianteTheme
import com.example.estudiante.view.ActividadActualScreen
import com.example.estudiante.view.AutorizacionScreen
import com.example.estudiante.view.CarrerasInteresScreen
import com.example.estudiante.view.ConMargenesSistema
import com.example.estudiante.view.DatosPersonalesScreen
import com.example.estudiante.view.FinalizarScreen
import com.example.estudiante.view.SedesInteresScreen
import com.example.estudiante.viewmodel.EstudianteViewModel
import com.example.estudiante.view.NivelInteresScreen

// Nombres de las pantallas en un solo lugar: evita errores de tipeo entre navigate() y composable().
object Rutas {
    const val AUTORIZACION = "autorizacion"
    const val DATOS_PERSONALES = "datosPersonales"
    const val ACTIVIDAD_ACTUAL = "actividadActual"
    const val SEDES_INTERES = "sedesInteres"
    const val CARRERAS_INTERES = "carrerasInteres"
    const val NIVEL_INTERES = "nivelInteres"

    const val FINAL = "final"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Íconos claros en la barra de estado, porque el encabezado de cada pantalla es oscuro
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContent {
            EstudianteTheme {
                val navController = rememberNavController()
                val context = LocalContext.current
                val repository = remember { EstudianteRepository(AppDatabase.getDatabase(context).estudianteDao()) }
                val estudianteViewModel: EstudianteViewModel = viewModel(
                    factory = viewModelFactory { initializer { EstudianteViewModel(repository) } }
                )

                // Cada pantalla maneja sus márgenes (barra de estado, navegación y teclado):
                // las primeras en PantallaFormulario y el resto dentro de ConMargenesSistema.
                NavHost(
                    navController = navController,
                    startDestination = Rutas.AUTORIZACION
                ) {
                    composable(Rutas.AUTORIZACION) {
                        AutorizacionScreen(navController, estudianteViewModel)
                    }
                    composable(Rutas.DATOS_PERSONALES) {
                        DatosPersonalesScreen(navController, estudianteViewModel)
                    }
                    composable(Rutas.ACTIVIDAD_ACTUAL) {
                        ActividadActualScreen(navController, estudianteViewModel)
                    }
                    composable(Rutas.SEDES_INTERES) {
                        ConMargenesSistema { SedesInteresScreen(navController, estudianteViewModel) }
                    }
                    composable(Rutas.CARRERAS_INTERES) {
                        ConMargenesSistema { CarrerasInteresScreen(navController, estudianteViewModel) }
                    }
                    composable(Rutas.NIVEL_INTERES) {
                        ConMargenesSistema { NivelInteresScreen(navController, estudianteViewModel) }
                    }
                    composable(Rutas.FINAL) {
                        ConMargenesSistema { FinalizarScreen(navController, estudianteViewModel) }
                    }
                }
            }
        }
    }
}