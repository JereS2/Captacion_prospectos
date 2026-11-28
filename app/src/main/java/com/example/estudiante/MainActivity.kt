package com.example.estudiante

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.estudiante.ui.theme.EstudianteTheme
import com.example.estudiante.view.ActividadActualScreen
import com.example.estudiante.view.AutorizacionScreen
import com.example.estudiante.view.CarrerasInteresScreen
import com.example.estudiante.view.DatosPersonalesScreen
import com.example.estudiante.view.FinalizarScreen
import com.example.estudiante.view.SedesInteresScreen
import com.example.estudiante.viewmodel.EstudianteViewModel
import com.example.estudiante.view.NivelInteresScreen
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.estudiante.view.admin.AdminScreen
import com.example.estudiante.view.admin.EventoFormularioScreen
import com.example.estudiante.view.admin.EventosScreen
import com.example.estudiante.view.admin.ProspectoDetalleScreen
import com.example.estudiante.view.admin.ProspectoEditarScreen
import com.example.estudiante.view.admin.ProspectosScreen
import com.example.estudiante.view.admin.ReporteScreen
import com.example.estudiante.view.admin.FeriadosScreen
import com.example.estudiante.viewmodel.FeriadosViewModel
import com.example.estudiante.viewmodel.ReporteViewModel
import com.example.estudiante.viewmodel.AdminViewModel
import com.example.estudiante.viewmodel.EventoFormularioViewModel
import com.example.estudiante.viewmodel.EventosViewModel
import com.example.estudiante.viewmodel.ProspectoDetalleViewModel
import com.example.estudiante.viewmodel.ProspectoEditarViewModel
import com.example.estudiante.viewmodel.ProspectosViewModel

// Nombres de las pantallas en un solo lugar: evita errores de tipeo entre navigate() y composable().
object Rutas {
    const val AUTORIZACION = "autorizacion"
    const val DATOS_PERSONALES = "datosPersonales"
    const val ACTIVIDAD_ACTUAL = "actividadActual"
    const val SEDES_INTERES = "sedesInteres"
    const val CARRERAS_INTERES = "carrerasInteres"
    const val NIVEL_INTERES = "nivelInteres"

    const val FINAL = "final"

    // Administración (personal de Duoc)
    const val ADMIN = "admin"
    const val EVENTOS = "eventos"
    const val EVENTO_FORMULARIO = "evento/formulario?id={id}"
    const val PROSPECTOS = "prospectos"
    const val PROSPECTO_DETALLE = "prospecto/{id}"
    const val PROSPECTO_EDITAR = "prospecto/{id}/editar"
    const val REPORTE = "reporte"
    const val FERIADOS = "feriados"

    // Sin id se crea un evento nuevo
    fun eventoFormulario(id: Long? = null) = if (id == null) "evento/formulario" else "evento/formulario?id=$id"
    fun prospectoDetalle(id: String) = "prospecto/$id"
    fun prospectoEditar(id: String) = "prospecto/$id/editar"
}

// Android 17 (API 37) exige este permiso para conectarse a IPs de la red local, que es donde
// corren los microservicios. Sin él las conexiones no fallan al instante: se agotan los 5 s del timeout.
private const val PERMISO_RED_LOCAL = "android.permission.ACCESS_LOCAL_NETWORK"
private const val API_RED_LOCAL = 37

class MainActivity : ComponentActivity() {

    // Si se rechaza, la app sigue funcionando sin conexión: los cupones quedan PENDIENTES
    private val pedirRedLocal = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) pedirPermisoRedLocal()
        // Íconos claros en la barra de estado, porque el encabezado de cada pantalla es oscuro
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContent {
            EstudianteTheme {
                val navController = rememberNavController()
                val contenedor = (application as CaptacionApp).contenedor
                val estudianteViewModel: EstudianteViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            EstudianteViewModel(contenedor.prospectoRepository, contenedor.eventoActivoStore)
                        }
                    }
                )

                // Cada pantalla maneja sus márgenes (barra de estado, navegación y teclado) en PantallaFormulario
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
                        SedesInteresScreen(navController, estudianteViewModel)
                    }
                    composable(Rutas.CARRERAS_INTERES) {
                        CarrerasInteresScreen(navController, estudianteViewModel)
                    }
                    composable(Rutas.NIVEL_INTERES) {
                        NivelInteresScreen(navController, estudianteViewModel)
                    }
                    composable(Rutas.FINAL) {
                        FinalizarScreen(navController, estudianteViewModel)
                    }

                    // ---------- Administración ----------
                    // Cada pantalla tiene su propio ViewModel, ligado a su entrada de navegación
                    composable(Rutas.ADMIN) {
                        AdminScreen(navController, viewModel(factory = viewModelFactory {
                            initializer { AdminViewModel(contenedor.prospectoRepository, contenedor.eventoActivoStore) }
                        }))
                    }
                    composable(Rutas.EVENTOS) { entrada ->
                        EventosScreen(navController, entrada, viewModel(factory = viewModelFactory {
                            initializer { EventosViewModel(contenedor.eventoRepository, contenedor.eventoActivoStore) }
                        }))
                    }
                    composable(
                        Rutas.EVENTO_FORMULARIO,
                        arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L })
                    ) { entrada ->
                        val id = entrada.arguments?.getLong("id")?.takeIf { it > 0 }
                        EventoFormularioScreen(navController, viewModel(factory = viewModelFactory {
                            initializer {
                                EventoFormularioViewModel(
                                    id,
                                    contenedor.eventoRepository,
                                    contenedor.eventoActivoStore,
                                    contenedor.feriadosRepository
                                )
                            }
                        }))
                    }
                    composable(Rutas.PROSPECTOS) { entrada ->
                        ProspectosScreen(navController, entrada, viewModel(factory = viewModelFactory {
                            initializer {
                                ProspectosViewModel(
                                    contenedor.prospectoRepository,
                                    contenedor.eventoRepository,
                                    contenedor.eventoActivoStore
                                )
                            }
                        }))
                    }
                    composable(Rutas.PROSPECTO_DETALLE) { entrada ->
                        val id = entrada.arguments?.getString("id").orEmpty()
                        ProspectoDetalleScreen(navController, entrada, viewModel(factory = viewModelFactory {
                            initializer { ProspectoDetalleViewModel(id, contenedor.prospectoRepository) }
                        }))
                    }
                    composable(Rutas.PROSPECTO_EDITAR) { entrada ->
                        val id = entrada.arguments?.getString("id").orEmpty()
                        ProspectoEditarScreen(navController, viewModel(factory = viewModelFactory {
                            initializer { ProspectoEditarViewModel(id, contenedor.prospectoRepository) }
                        }))
                    }
                    composable(Rutas.REPORTE) {
                        ReporteScreen(navController, viewModel(factory = viewModelFactory {
                            initializer {
                                ReporteViewModel(
                                    contenedor.prospectoRepository,
                                    contenedor.eventoRepository,
                                    contenedor.eventoActivoStore
                                )
                            }
                        }))
                    }
                    composable(Rutas.FERIADOS) {
                        FeriadosScreen(navController, viewModel(factory = viewModelFactory {
                            initializer { FeriadosViewModel(contenedor.feriadosRepository) }
                        }))
                    }
                }
            }
        }
    }

    private fun pedirPermisoRedLocal() {
        if (Build.VERSION.SDK_INT >= API_RED_LOCAL &&
            checkSelfPermission(PERMISO_RED_LOCAL) != PackageManager.PERMISSION_GRANTED
        ) {
            pedirRedLocal.launch(PERMISO_RED_LOCAL)
        }
    }
}