package com.example.estudiante.util

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.testing.TestNavHostController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.estudiante.Rutas
import com.example.estudiante.data.external.Feriado
import com.example.estudiante.data.external.FeriadosRepository
import com.example.estudiante.remote.dto.CarreraReporteDto
import com.example.estudiante.repository.EventoRepository
import com.example.estudiante.repository.ProspectoRepository
import com.example.estudiante.repository.ResultadoSincronizacion
import com.example.estudiante.ui.theme.EstudianteTheme
import com.example.estudiante.view.admin.AdminScreen
import com.example.estudiante.view.admin.EventoFormularioScreen
import com.example.estudiante.view.admin.EventosScreen
import com.example.estudiante.view.admin.FeriadosScreen
import com.example.estudiante.view.admin.ProspectoDetalleScreen
import com.example.estudiante.view.admin.ProspectoEditarScreen
import com.example.estudiante.view.admin.ProspectosScreen
import com.example.estudiante.view.admin.ReporteScreen
import com.example.estudiante.viewmodel.AdminViewModel
import com.example.estudiante.viewmodel.EventoFormularioViewModel
import com.example.estudiante.viewmodel.EventosViewModel
import com.example.estudiante.viewmodel.FeriadosViewModel
import com.example.estudiante.viewmodel.ProspectoDetalleViewModel
import com.example.estudiante.viewmodel.ProspectoEditarViewModel
import com.example.estudiante.viewmodel.ProspectosViewModel
import com.example.estudiante.viewmodel.ReporteViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Base de las pruebas de las pantallas de administración: arma la misma navegación que
 * MainActivity, con ViewModels reales y repositorios simulados con MockK (sin servidor).
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h1800dp")
abstract class PruebaPantallaAdmin {

    @get:Rule
    val compose = createComposeRule()

    protected val prospectos: ProspectoRepository = mockk()
    protected val eventos: EventoRepository = mockk()
    protected val feriados: FeriadosRepository = mockk()
    protected val eventoActivo = EventoActivoFalso()
    protected val pendientes = MutableStateFlow(0)
    protected var hoy: LocalDate = LocalDate.of(2026, 11, 28)
    protected lateinit var nav: TestNavHostController

    protected val feria = DatosDePrueba.evento(id = 1, nombre = "Feria Vocacional Santiago")
    protected val charla = DatosDePrueba.evento(id = 2, nombre = "Charla Liceo Maipú", fecha = "2026-11-28")
    protected val camila = DatosDePrueba.prospecto()
    protected val matias = DatosDePrueba.prospecto(
        id = "b2", rut = "19876543-0", nombre = "Matías", carreras = listOf("Publicidad"), eventoId = 2
    )
    protected val inmaculada = Feriado(LocalDate.of(2026, 12, 8), "Inmaculada Concepción", true)

    @Before
    fun respuestasPorDefecto() {
        every { prospectos.contarPendientes() } returns pendientes
        coEvery { prospectos.sincronizarPendientes() } returns Result.success(ResultadoSincronizacion(0, 0, emptyList()))
        coEvery { prospectos.listarRemotos(any()) } returns Result.success(listOf(camila, matias))
        coEvery { prospectos.obtenerRemoto(any()) } returns Result.success(camila)
        coEvery { prospectos.reporteCarreras(any()) } returns Result.success(
            listOf(CarreraReporteDto("Ingeniería en Informática", 4, 2), CarreraReporteDto("Publicidad", 2, 1))
        )
        coEvery { eventos.listar() } returns Result.success(listOf(feria, charla))
        coEvery { eventos.obtener(1) } returns Result.success(feria)
        coEvery { feriados.feriados(any(), any()) } returns Result.success(listOf(inmaculada))
        coEvery { feriados.feriadoEn(any()) } returns null
        coEvery { feriados.feriadoEn(inmaculada.fecha) } returns inmaculada
    }

    /** Dibuja la administración y navega a [ruta] (Administración queda como pantalla anterior). */
    protected fun montar(ruta: String = Rutas.ADMIN) {
        compose.setContent {
            nav = TestNavHostController(LocalContext.current).apply {
                navigatorProvider.addNavigator(ComposeNavigator())
            }
            EstudianteTheme {
                NavHost(nav, startDestination = Rutas.ADMIN) {
                    composable(Rutas.ADMIN) {
                        AdminScreen(nav, viewModel(factory = viewModelFactory {
                            initializer { AdminViewModel(prospectos, eventoActivo) }
                        }))
                    }
                    composable(Rutas.EVENTOS) { entrada ->
                        EventosScreen(nav, entrada, viewModel(factory = viewModelFactory {
                            initializer { EventosViewModel(eventos, eventoActivo) }
                        }))
                    }
                    composable(
                        Rutas.EVENTO_FORMULARIO,
                        arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = -1L })
                    ) { entrada ->
                        val id = entrada.arguments?.getLong("id")?.takeIf { it > 0 }
                        EventoFormularioScreen(nav, viewModel(factory = viewModelFactory {
                            initializer { EventoFormularioViewModel(id, eventos, eventoActivo, feriados) }
                        }))
                    }
                    composable(Rutas.PROSPECTOS) { entrada ->
                        ProspectosScreen(nav, entrada, viewModel(factory = viewModelFactory {
                            initializer { ProspectosViewModel(prospectos, eventos, eventoActivo) }
                        }))
                    }
                    composable(Rutas.PROSPECTO_DETALLE) { entrada ->
                        val id = entrada.arguments?.getString("id").orEmpty()
                        ProspectoDetalleScreen(nav, entrada, viewModel(factory = viewModelFactory {
                            initializer { ProspectoDetalleViewModel(id, prospectos) }
                        }))
                    }
                    composable(Rutas.PROSPECTO_EDITAR) { entrada ->
                        val id = entrada.arguments?.getString("id").orEmpty()
                        ProspectoEditarScreen(nav, viewModel(factory = viewModelFactory {
                            initializer { ProspectoEditarViewModel(id, prospectos) }
                        }))
                    }
                    composable(Rutas.REPORTE) {
                        ReporteScreen(nav, viewModel(factory = viewModelFactory {
                            initializer { ReporteViewModel(prospectos, eventos, eventoActivo) }
                        }))
                    }
                    composable(Rutas.FERIADOS) {
                        FeriadosScreen(nav, viewModel(factory = viewModelFactory {
                            initializer { FeriadosViewModel(feriados) { hoy } }
                        }))
                    }
                }
            }
        }
        if (ruta != Rutas.ADMIN) compose.runOnIdle { nav.navigate(ruta) }
        compose.waitForIdle()
    }

    protected val rutaActual get() = nav.currentDestination?.route

    protected fun campo(etiqueta: String) = compose.onNode(hasSetTextAction() and hasText(etiqueta))

    /** Espera a que aparezca un texto, por ejemplo un snackbar que se muestra unos segundos. */
    protected fun esperarTexto(texto: String) {
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
