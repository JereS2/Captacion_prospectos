package com.example.estudiante

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
        enableEdgeToEdge()
        setContent {
            EstudianteTheme {
                val navController = rememberNavController()
                val context = LocalContext.current
                val repository = remember { EstudianteRepository(AppDatabase.getDatabase(context).estudianteDao()) }
                val estudianteViewModel: EstudianteViewModel = viewModel(
                    factory = viewModelFactory { initializer { EstudianteViewModel(repository) } }
                )

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Rutas.AUTORIZACION,
                        modifier = Modifier
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                            .imePadding()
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
                        composable(Rutas.SEDES_INTERES) { SedesInteresScreen(navController, estudianteViewModel)
                        }
                        composable(Rutas.CARRERAS_INTERES) { CarrerasInteresScreen(navController, estudianteViewModel)
                        }
                        composable(Rutas.NIVEL_INTERES) { NivelInteresScreen(navController, estudianteViewModel)
                        }
                        composable(Rutas.FINAL) { FinalizarScreen(navController, estudianteViewModel)
                        }
                    }
                }
            }
        }
    }
}