package com.example.estudiante.viewmodel

import app.cash.turbine.test
import com.example.estudiante.remote.dto.ProspectoDto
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ProspectosViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var prospectos: ProspectoRepository
    private lateinit var eventos: EventoRepository
    private val camila = DatosDePrueba.prospecto()
    private val matias = DatosDePrueba.prospecto(id = "b", rut = "19876543-0", nombre = "Matías", eventoId = 2)

    @Before
    fun setUp() {
        prospectos = mockk()
        eventos = mockk()
        coEvery { eventos.listar() } returns Result.success(listOf(DatosDePrueba.evento(1), DatosDePrueba.evento(2)))
    }

    private fun crear(activo: EventoActivo? = null) =
        ProspectosViewModel(prospectos, eventos, EventoActivoFalso(activo))

    @Test
    fun `el filtro parte en el evento activo`() {
        // Act
        val viewModel = crear(EventoActivo(2, "Charla"))

        // Assert
        assertEquals(2L, viewModel.filtroEventoId.value)
    }

    @Test
    fun `sin evento activo el filtro parte en todos`() {
        // Act + Assert
        assertNull(crear().filtroEventoId.value)
    }

    @Test
    fun `al cargar pasa de Loading a Success y trae los eventos para el filtro`() = runTest {
        // Arrange
        val respuesta = CompletableDeferred<Result<List<ProspectoDto>>>()
        coEvery { prospectos.listarRemotos(null) } coAnswers { respuesta.await() }
        val viewModel = crear()

        viewModel.estado.test {
            // Act
            viewModel.cargar()

            // Assert
            assertEquals(UiState.Loading, awaitItem())
            respuesta.complete(Result.success(listOf(camila, matias)))
            assertEquals(UiState.Success(listOf(camila, matias)), awaitItem())
        }
        assertEquals(2, viewModel.eventos.value.size)
    }

    @Test
    fun `con el servidor caido pasa a Error`() = runTest {
        // Arrange
        coEvery { prospectos.listarRemotos(any()) } returns Result.failure(IllegalStateException("SIN CONEXIÓN"))
        val viewModel = crear()

        // Act
        viewModel.cargar()

        // Assert
        assertEquals(UiState.Error("SIN CONEXIÓN"), viewModel.estado.value)
    }

    @Test
    fun `si ms-eventos no responde igual se listan los prospectos`() = runTest {
        // Arrange
        coEvery { eventos.listar() } returns Result.failure(IllegalStateException("SIN CONEXIÓN"))
        coEvery { prospectos.listarRemotos(null) } returns Result.success(listOf(camila))
        val viewModel = crear()

        // Act
        viewModel.cargar()

        // Assert
        assertEquals(UiState.Success(listOf(camila)), viewModel.estado.value)
        assertEquals(emptyList<Any>(), viewModel.eventos.value)
    }

    @Test
    fun `los eventos del filtro se piden una sola vez`() = runTest {
        // Arrange
        coEvery { prospectos.listarRemotos(any()) } returns Result.success(emptyList())
        val viewModel = crear()

        // Act
        viewModel.cargar()
        viewModel.cargar()

        // Assert
        coVerify(exactly = 1) { eventos.listar() }
    }

    @Test
    fun `cambiar el filtro vuelve a pedir la lista de ese evento`() = runTest {
        // Arrange
        coEvery { prospectos.listarRemotos(null) } returns Result.success(listOf(camila, matias))
        coEvery { prospectos.listarRemotos(2) } returns Result.success(listOf(matias))
        val viewModel = crear()
        viewModel.cargar()

        // Act
        viewModel.cambiarFiltro(2)

        // Assert
        assertEquals(2L, viewModel.filtroEventoId.value)
        assertEquals(UiState.Success(listOf(matias)), viewModel.estado.value)
    }

    @Test
    fun `elegir el mismo filtro no vuelve a cargar`() = runTest {
        // Arrange
        coEvery { prospectos.listarRemotos(null) } returns Result.success(listOf(camila))
        val viewModel = crear()
        viewModel.cargar()

        // Act
        viewModel.cambiarFiltro(null)

        // Assert
        coVerify(exactly = 1) { prospectos.listarRemotos(null) }
    }

    @Test
    fun `si falla una actualizacion se conserva la lista y se avisa`() = runTest {
        // Arrange
        coEvery { prospectos.listarRemotos(null) } returns Result.success(listOf(camila)) andThen
            Result.failure(IllegalStateException("SIN CONEXIÓN"))
        val viewModel = crear()
        viewModel.cargar()

        viewModel.mensajes.test {
            // Act
            viewModel.cargar()

            // Assert
            assertEquals("SIN CONEXIÓN", awaitItem())
        }
        assertEquals(UiState.Success(listOf(camila)), viewModel.estado.value)
    }
}
