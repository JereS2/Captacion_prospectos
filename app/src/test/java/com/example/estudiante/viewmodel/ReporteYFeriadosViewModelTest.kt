package com.example.estudiante.viewmodel

import app.cash.turbine.test
import com.example.estudiante.data.external.Feriado
import com.example.estudiante.data.external.FeriadosRepository
import com.example.estudiante.remote.dto.CarreraReporteDto
import com.example.estudiante.repository.EventoActivo
import com.example.estudiante.repository.EventoRepository
import com.example.estudiante.repository.ProspectoRepository
import com.example.estudiante.util.DatosDePrueba
import com.example.estudiante.util.EventoActivoFalso
import com.example.estudiante.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class ReporteYFeriadosViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var prospectos: ProspectoRepository
    private lateinit var eventos: EventoRepository
    private lateinit var feriados: FeriadosRepository

    private val informatica = CarreraReporteDto("Ingeniería en Informática", 5, 2)
    private val hoy = LocalDate.of(2026, 11, 28)
    private val anioNuevo = Feriado(LocalDate.of(2026, 1, 1), "Año Nuevo", true)
    private val inmaculada = Feriado(LocalDate.of(2026, 12, 8), "Inmaculada Concepción", true)
    private val navidad = Feriado(LocalDate.of(2026, 12, 25), "Navidad", true)

    @Before
    fun setUp() {
        prospectos = mockk()
        eventos = mockk()
        feriados = mockk()
        coEvery { eventos.listar() } returns Result.success(listOf(DatosDePrueba.evento(1)))
    }

    // ---------- Reporte de carreras ----------

    @Test
    fun `el reporte pasa de Loading a Success al abrirse`() = runTest {
        // Arrange
        val respuesta = CompletableDeferred<Result<List<CarreraReporteDto>>>()
        coEvery { prospectos.reporteCarreras(null) } coAnswers { respuesta.await() }

        // Act
        val viewModel = ReporteViewModel(prospectos, eventos, EventoActivoFalso())

        // Assert
        viewModel.estado.test {
            assertEquals(UiState.Loading, awaitItem())
            respuesta.complete(Result.success(listOf(informatica)))
            assertEquals(UiState.Success(listOf(informatica)), awaitItem())
        }
    }

    @Test
    fun `el reporte parte filtrado por el evento activo`() = runTest {
        // Arrange
        coEvery { prospectos.reporteCarreras(1) } returns Result.success(listOf(informatica))

        // Act
        val viewModel = ReporteViewModel(prospectos, eventos, EventoActivoFalso(EventoActivo(1, "Feria")))

        // Assert
        assertEquals(1L, viewModel.filtroEventoId.value)
        coVerify { prospectos.reporteCarreras(1) }
    }

    @Test
    fun `con el servidor caido el reporte muestra Error`() = runTest {
        // Arrange
        coEvery { prospectos.reporteCarreras(any()) } returns Result.failure(IllegalStateException("SIN CONEXIÓN"))

        // Act
        val viewModel = ReporteViewModel(prospectos, eventos, EventoActivoFalso())

        // Assert
        assertEquals(UiState.Error("SIN CONEXIÓN"), viewModel.estado.value)
    }

    @Test
    fun `cambiar el filtro pide el reporte de ese evento`() = runTest {
        // Arrange
        coEvery { prospectos.reporteCarreras(null) } returns Result.success(listOf(informatica))
        coEvery { prospectos.reporteCarreras(1) } returns Result.success(emptyList())
        val viewModel = ReporteViewModel(prospectos, eventos, EventoActivoFalso())

        // Act
        viewModel.cambiarFiltro(1)
        viewModel.cambiarFiltro(1)   // repetir el mismo no recarga

        // Assert
        assertEquals(UiState.Success(emptyList<CarreraReporteDto>()), viewModel.estado.value)
        coVerify(exactly = 1) { prospectos.reporteCarreras(1) }
    }

    @Test
    fun `actualizar el reporte usa el indicador de refresco`() = runTest {
        // Arrange
        val segunda = CompletableDeferred<Result<List<CarreraReporteDto>>>()
        var llamadas = 0
        coEvery { prospectos.reporteCarreras(null) } coAnswers {
            if (llamadas++ == 0) Result.success(listOf(informatica)) else segunda.await()
        }
        val viewModel = ReporteViewModel(prospectos, eventos, EventoActivoFalso())

        // Act
        viewModel.cargar()
        val durante = viewModel.refrescando.value
        segunda.complete(Result.success(listOf(informatica)))

        // Assert
        assertTrue(durante)
        assertFalse(viewModel.refrescando.value)
    }

    // ---------- Feriados (API externa) ----------

    @Test
    fun `feriados del anio actual pasan de Loading a Success`() = runTest {
        // Arrange
        val respuesta = CompletableDeferred<Result<List<Feriado>>>()
        coEvery { feriados.feriados(2026, false) } coAnswers { respuesta.await() }

        // Act
        val viewModel = FeriadosViewModel(feriados) { hoy }

        // Assert
        assertEquals(2026, viewModel.anio)
        viewModel.estado.test {
            assertEquals(UiState.Loading, awaitItem())
            respuesta.complete(Result.success(listOf(anioNuevo, inmaculada)))
            assertEquals(UiState.Success(listOf(anioNuevo, inmaculada)), awaitItem())
        }
    }

    @Test
    fun `sin internet los feriados muestran Error`() = runTest {
        // Arrange
        coEvery { feriados.feriados(2026, false) } returns
            Result.failure(IllegalStateException("NO SE PUDO CONECTAR CON EL SERVICIO DE FERIADOS"))

        // Act
        val viewModel = FeriadosViewModel(feriados) { hoy }

        // Assert
        assertEquals(UiState.Error("NO SE PUDO CONECTAR CON EL SERVICIO DE FERIADOS"), viewModel.estado.value)
    }

    @Test
    fun `deslizar para actualizar ignora la cache`() = runTest {
        // Arrange
        coEvery { feriados.feriados(2026, any()) } returns Result.success(listOf(anioNuevo))
        val viewModel = FeriadosViewModel(feriados) { hoy }

        // Act
        viewModel.cargar(forzar = true)

        // Assert
        coVerify { feriados.feriados(2026, true) }
        assertFalse(viewModel.refrescando.value)
    }

    @Test
    fun `se distingue feriado pasado, de hoy y proximo`() {
        // Arrange
        coEvery { feriados.feriados(any(), any()) } returns Result.success(emptyList())
        val viewModel = FeriadosViewModel(feriados) { hoy }
        val deHoy = Feriado(hoy, "Feriado de prueba", true)

        // Act + Assert
        assertTrue(viewModel.yaPaso(anioNuevo))
        assertFalse(viewModel.yaPaso(deHoy))
        assertTrue(viewModel.esHoy(deHoy))
        assertFalse(viewModel.esHoy(inmaculada))
    }

    @Test
    fun `el proximo feriado es el primero desde hoy y se cuentan los dias`() {
        // Arrange
        coEvery { feriados.feriados(any(), any()) } returns Result.success(emptyList())
        val viewModel = FeriadosViewModel(feriados) { hoy }

        // Act
        val proximo = viewModel.proximo(listOf(anioNuevo, inmaculada, navidad))

        // Assert
        assertEquals(inmaculada, proximo)
        assertEquals(10L, viewModel.diasHasta(inmaculada))
    }

    @Test
    fun `si ya pasaron todos no hay proximo feriado`() {
        // Arrange
        coEvery { feriados.feriados(any(), any()) } returns Result.success(emptyList())
        val viewModel = FeriadosViewModel(feriados) { LocalDate.of(2026, 12, 31) }

        // Act + Assert
        assertNull(viewModel.proximo(listOf(anioNuevo, inmaculada, navidad)))
    }
}
