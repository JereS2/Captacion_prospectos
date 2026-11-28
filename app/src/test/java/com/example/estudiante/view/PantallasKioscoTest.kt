package com.example.estudiante.view

import android.app.DatePickerDialog
import android.database.sqlite.SQLiteException
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.testing.TestNavHostController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.estudiante.Rutas
import com.example.estudiante.model.CatalogoAfirmaciones
import com.example.estudiante.model.CatalogoCarreras
import com.example.estudiante.repository.ProspectoRepository
import com.example.estudiante.repository.ResultadoSincronizacion
import com.example.estudiante.ui.theme.EstudianteTheme
import com.example.estudiante.util.EventoActivoFalso
import com.example.estudiante.viewmodel.EstudianteUIState
import com.example.estudiante.viewmodel.EstudianteViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import java.util.Calendar

/** Pantallas del kiosco dibujadas con Robolectric: textos, errores, botones y navegación. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h1800dp")
class PantallasKioscoTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var repository: ProspectoRepository
    private lateinit var viewModel: EstudianteViewModel
    private lateinit var nav: TestNavHostController
    private val enlacesAbiertos = mutableListOf<String>()

    @Before
    fun setUp() {
        repository = mockk()
        coEvery { repository.insertar(any()) } returns Unit
        coEvery { repository.sincronizar(any()) } returns Result.success(ResultadoSincronizacion(1, 1, emptyList()))
        viewModel = EstudianteViewModel(repository, EventoActivoFalso())
    }

    /** Dibuja el flujo del kiosco partiendo en [inicio]; la ruta anterior queda en el historial. */
    private fun montar(inicio: String, anterior: String? = null) {
        compose.setContent {
            nav = TestNavHostController(LocalContext.current).apply {
                navigatorProvider.addNavigator(ComposeNavigator())
            }
            CompositionLocalProvider(LocalUriHandler provides object : UriHandler {
                override fun openUri(uri: String) { enlacesAbiertos += uri }
            }) {
                EstudianteTheme {
                    NavHost(nav, startDestination = anterior ?: inicio) {
                        composable(Rutas.AUTORIZACION) { AutorizacionScreen(nav, viewModel) }
                        composable(Rutas.DATOS_PERSONALES) { DatosPersonalesScreen(nav, viewModel) }
                        composable(Rutas.ACTIVIDAD_ACTUAL) { ActividadActualScreen(nav, viewModel) }
                        composable(Rutas.SEDES_INTERES) { SedesInteresScreen(nav, viewModel) }
                        composable(Rutas.CARRERAS_INTERES) { CarrerasInteresScreen(nav, viewModel) }
                        composable(Rutas.NIVEL_INTERES) { NivelInteresScreen(nav, viewModel) }
                        composable(Rutas.FINAL) { FinalizarScreen(nav, viewModel) }
                        composable(Rutas.ADMIN) { }
                    }
                }
            }
        }
        if (anterior != null) compose.runOnIdle { nav.navigate(inicio) }
        compose.waitForIdle()
    }

    private val rutaActual get() = nav.currentDestination?.route

    private fun campo(etiqueta: String) = compose.onNode(hasSetTextAction() and hasText(etiqueta))

    private fun tocar(texto: String) = compose.onNodeWithText(texto).performScrollTo().performClick()

    // ---------- Paso 1: Autorización ----------

    @Test
    fun `Continuar esta deshabilitado hasta que se autoriza`() {
        // Arrange
        montar(Rutas.AUTORIZACION)

        // Assert
        compose.onNodeWithText("¡Hola!").assertIsDisplayed()
        compose.onNodeWithText("Continuar").assertIsNotEnabled()

        // Act
        compose.onNodeWithText("Sí, autorizo").performClick()

        // Assert
        compose.onNodeWithText("Continuar").assertIsEnabled()
    }

    @Test
    fun `autorizar y continuar lleva a datos personales`() {
        // Arrange
        montar(Rutas.AUTORIZACION)

        // Act
        compose.onNodeWithText("Sí, autorizo").performClick()
        compose.onNodeWithText("Continuar").performClick()

        // Assert
        assertEquals(Rutas.DATOS_PERSONALES, rutaActual)
    }

    @Test
    fun `el engranaje abre la administracion y el enlace abre la pagina de Duoc`() {
        // Arrange
        montar(Rutas.AUTORIZACION)

        // Act
        compose.onNodeWithText("Más información en duoc.cl/consentimiento-informado").performClick()
        compose.onNodeWithContentDescription("Administración").performClick()

        // Assert
        assertEquals(listOf("https://www.duoc.cl/consentimiento-informado"), enlacesAbiertos)
        assertEquals(Rutas.ADMIN, rutaActual)
    }

    // ---------- Paso 2: Datos personales ----------

    @Test
    fun `datos personales vacios muestran los errores y no avanzan`() {
        // Arrange
        montar(Rutas.DATOS_PERSONALES)

        // Act
        compose.onNodeWithText("Continuar").performClick()

        // Assert
        assertTrue(compose.onAllNodesWithText("NO PUEDE ESTAR VACÍO").fetchSemanticsNodes().size >= 6)
        compose.onNodeWithText("DEBE SELECCIONAR FECHA").assertExists()
        compose.onNodeWithText("DEBE SELECCIONAR GÉNERO").assertExists()
        assertEquals(Rutas.DATOS_PERSONALES, rutaActual)
    }

    @Test
    fun `datos personales correctos avanzan a actividad actual`() {
        // Arrange
        montar(Rutas.DATOS_PERSONALES)
        viewModel.onFechaNacimientoChange(Calendar.getInstance().apply { add(Calendar.YEAR, -18) }.timeInMillis)

        // Act
        campo("Rut (ej: 12345678-9)").performTextInput("12345678-5")
        campo("Nombre").performTextInput("Camila")
        campo("Apellidos").performTextInput("Rojas Fuentes")
        tocar("Femenino")
        campo("Comuna donde vives").performScrollTo().performTextInput("Santiago")
        campo("Celular (ej: 912345678)").performScrollTo().performTextInput("912345678")
        campo("E-mail").performScrollTo().performTextInput("camila@gmail.com")
        compose.onNodeWithText("Continuar").performClick()

        // Assert
        assertEquals(Rutas.ACTIVIDAD_ACTUAL, rutaActual)
        assertEquals("Camila", viewModel.estado.value.nombre)
    }

    @Test
    fun `el campo de fecha abre el calendario y Atras vuelve`() {
        // Arrange
        montar(Rutas.DATOS_PERSONALES, anterior = Rutas.AUTORIZACION)
        viewModel.onFechaNacimientoChange(Calendar.getInstance().apply { set(2008, 2, 14) }.timeInMillis)
        compose.waitForIdle()

        // Act
        compose.onNodeWithText("14/03/2008").performClick()
        val calendario = ShadowDialog.getLatestDialog() as DatePickerDialog
        calendario.updateDate(2007, 5, 1)
        calendario.getButton(DatePickerDialog.BUTTON_POSITIVE).performClick()
        compose.onNodeWithText("Atrás").performClick()

        // Assert
        assertEquals(2007, Calendar.getInstance().apply { timeInMillis = viewModel.estado.value.fechaNacimiento!! }.get(Calendar.YEAR))
        assertEquals(Rutas.AUTORIZACION, rutaActual)
    }

    // ---------- Paso 3: Actividad actual ----------

    @Test
    fun `elegir Otra muestra el campo para especificarla`() {
        // Arrange
        montar(Rutas.ACTIVIDAD_ACTUAL)
        compose.onNodeWithText("Especifique otra actividad").assertDoesNotExist()

        // Act
        tocar("Otra")
        compose.onNodeWithText("Continuar").performClick()

        // Assert
        compose.onNodeWithText("Especifique otra actividad").assertExists()
        compose.onNodeWithText("DEBE ESPECIFICAR LA ACTIVIDAD").assertExists()
    }

    @Test
    fun `actividad completa avanza a sedes`() {
        // Arrange
        montar(Rutas.ACTIVIDAD_ACTUAL)

        // Act
        tocar("4° Medio")
        campo("Establecimiento").performTextInput("Liceo A-123")
        campo("Comuna de tu establecimiento").performTextInput("Maipú")
        tocar("Vespertina")
        campo("Especifique otra actividad").assertDoesNotExist()
        compose.onNodeWithText("Continuar").performClick()

        // Assert
        assertEquals(Rutas.SEDES_INTERES, rutaActual)
        assertEquals("Vespertina - La V: 19.00 a 22.45 S: 08.30 a 16.00 hrs", viewModel.estado.value.jornada)
    }

    // ---------- Paso 4: Sedes ----------

    @Test
    fun `sin sedes muestra error y al marcar una cuenta y avanza`() {
        // Arrange
        montar(Rutas.SEDES_INTERES)

        // Act
        compose.onNodeWithText("Continuar").performClick()
        compose.onNodeWithText("DEBE ELEGIR AL MENOS UNA SEDE").assertExists()
        tocar("Alameda (Santiago Centro)")

        // Assert
        compose.onNodeWithText("Puedes marcar más de una. Seleccionadas: 1").assertExists()

        // Act
        compose.onNodeWithText("Continuar").performClick()

        // Assert
        assertEquals(Rutas.CARRERAS_INTERES, rutaActual)
    }

    // ---------- Paso 5: Carreras ----------

    @Test
    fun `el buscador filtra carreras sin importar tildes`() {
        // Arrange
        montar(Rutas.CARRERAS_INTERES)

        // Act
        campo("Buscar carrera").performTextInput("informatica biomedica")

        // Assert
        compose.onNodeWithText("Informática Biomédica").assertExists()
        compose.onNodeWithText("Auditoría").assertDoesNotExist()
    }

    @Test
    fun `busqueda sin resultados avisa y se puede borrar`() {
        // Arrange
        montar(Rutas.CARRERAS_INTERES)

        // Act
        campo("Buscar carrera").performTextInput("astronauta")

        // Assert
        compose.onNodeWithText("No hay carreras que coincidan con tu búsqueda.").assertExists()

        // Act
        compose.onNodeWithContentDescription("Borrar búsqueda").performClick()

        // Assert
        compose.onNodeWithText("No hay carreras que coincidan con tu búsqueda.").assertDoesNotExist()
    }

    @Test
    fun `elegir tres carreras deshabilita el resto y se puede reordenar`() {
        // Arrange
        montar(Rutas.CARRERAS_INTERES)
        val tres = CatalogoCarreras.todas.take(3)

        // Act: marcar desde el buscador
        tres.forEach { carrera ->
            campo("Buscar carrera").performTextInput(carrera.nombre)
            // La opción marcable, no el buscador (que contiene el mismo texto)
            compose.onNode(hasText(carrera.etiqueta) and isToggleable()).performClick()
            compose.onNodeWithContentDescription("Borrar búsqueda").performClick()
        }

        // Assert
        compose.onNodeWithText("Tus prioridades (3/3)").assertExists()

        // Act: la tercera sube, la primera baja y luego se quita la segunda
        compose.onAllNodesWithContentDescription("Subir prioridad")[2].performClick()
        compose.onAllNodesWithContentDescription("Bajar prioridad")[0].performClick()
        compose.onAllNodesWithContentDescription("Quitar carrera")[1].performClick()

        // Assert
        assertEquals(listOf(tres[2].id, tres[1].id), viewModel.estado.value.carreras)
    }

    @Test
    fun `sin carreras muestra error y con una avanza al ultimo paso`() {
        // Arrange
        montar(Rutas.CARRERAS_INTERES)

        // Act
        compose.onNodeWithText("Continuar").performClick()

        // Assert
        compose.onNodeWithText("DEBE ELEGIR AL MENOS UNA CARRERA").assertExists()

        // Act
        viewModel.onCarreraToggle(CatalogoCarreras.todas.first().id)
        compose.onNodeWithText("Continuar").performClick()

        // Assert
        assertEquals(Rutas.NIVEL_INTERES, rutaActual)
    }

    // ---------- Paso 6: Nivel de interés ----------

    @Test
    fun `finalizar sin responder muestra los errores`() {
        // Arrange
        montar(Rutas.NIVEL_INTERES)

        // Act
        compose.onNodeWithText("Finalizar").performClick()

        // Assert
        compose.onNodeWithText("DEBE SELECCIONAR UN NIVEL DE INTERÉS").assertExists()
        compose.onNodeWithText("DEBE SELECCIONAR UNA AFIRMACIÓN").assertExists()
        coVerify(exactly = 0) { repository.insertar(any()) }
    }

    @Test
    fun `finalizar con todo respondido guarda y muestra el agradecimiento`() {
        // Arrange
        llenarHastaNivelDeInteres()
        montar(Rutas.NIVEL_INTERES)

        // Act
        tocar("Alto")
        tocar(CatalogoAfirmaciones.textos[1])
        compose.onNodeWithText("Finalizar").performClick()

        // Assert
        assertEquals(Rutas.FINAL, rutaActual)
        coVerify(exactly = 1) { repository.insertar(any()) }
    }

    @Test
    fun `si la base de datos falla se muestra el error bajo las opciones`() {
        // Arrange
        llenarHastaNivelDeInteres()
        coEvery { repository.insertar(any()) } throws SQLiteException("disco lleno")
        montar(Rutas.NIVEL_INTERES)

        // Act
        tocar("Medio")
        tocar(CatalogoAfirmaciones.textos[0])
        compose.onNodeWithText("Finalizar").performClick()

        // Assert
        compose.onNodeWithText("NO SE PUDO GUARDAR. INTENTA DE NUEVO").assertExists()
        assertEquals(Rutas.NIVEL_INTERES, rutaActual)
    }

    // ---------- Pantalla final ----------

    @Test
    fun `la pantalla final limpia el formulario y vuelve sola al inicio`() {
        // Arrange
        viewModel.onNombreChange("Camila")
        compose.mainClock.autoAdvance = false
        montar(Rutas.FINAL)

        // Assert: apenas aparece, los datos ya no están
        compose.onNodeWithText("¡Gracias por responder!").assertExists()
        assertEquals(EstudianteUIState(), viewModel.estado.value)

        // Act: pasan los 5 segundos de espera
        compose.mainClock.advanceTimeBy(5_500)
        compose.waitForIdle()

        // Assert
        assertEquals(Rutas.AUTORIZACION, rutaActual)
    }

    @Test
    fun `Nuevo registro vuelve al inicio sin esperar`() {
        // Arrange
        montar(Rutas.FINAL)

        // Act
        compose.onNodeWithText("Nuevo registro").performClick()

        // Assert
        assertEquals(Rutas.AUTORIZACION, rutaActual)
    }

    // ---------- Ayudas ----------

    private fun llenarHastaNivelDeInteres() = with(viewModel) {
        onAutorizoChange(true)
        onRutChange("12345678-5")
        onNombreChange("Camila")
        onApellidosChange("Rojas")
        onFechaNacimientoChange(Calendar.getInstance().apply { add(Calendar.YEAR, -18) }.timeInMillis)
        onGeneroChange("Femenino")
        onComunaChange("Santiago")
        onCelularChange("912345678")
        onEmailChange("camila@gmail.com")
        onActividadActualChange("4° Medio")
        onEstablecimientoChange("Liceo A-123")
        onComunaEstablecimientoChange("Maipú")
        onJornadaChange("Diurna - La V: 08.30 a 19.00 hrs")
        onSedeChange("Alameda")
        onCarreraToggle(CatalogoCarreras.todas.first().id)
    }
}
