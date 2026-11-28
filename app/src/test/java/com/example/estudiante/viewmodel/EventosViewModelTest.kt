package com.example.estudiante.viewmodel

import app.cash.turbine.test
import com.example.estudiante.remote.dto.EventoDto
import com.example.estudiante.repository.EventoActivo
import com.example.estudiante.repository.EventoRepository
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
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class EventosViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: EventoRepository
    private lateinit var eventoActivo: EventoActivoFalso
    private lateinit var viewModel: EventosViewModel

    private val feria = DatosDePrueba.evento(id = 1, nombre = "Feria Santiago")
    private val charla = DatosDePrueba.evento(id = 2, nombre = "Charla Maipú")

    @Before
    fun setUp() {
        repository = mockk()
        eventoActivo = EventoActivoFalso()
        viewModel = EventosViewModel(repository, eventoActivo)
    }

    @Test
    fun `al cargar pasa de Loading a Success con los eventos`() = runTest {
        // Arrange
        val respuesta = CompletableDeferred<Result<List<EventoDto>>>()
        coEvery { repository.listar() } coAnswers { respuesta.await() }

        viewModel.estado.test {
            // Act
            viewModel.cargar()

            // Assert
            assertEquals(UiState.Loading, awaitItem())
            respuesta.complete(Result.success(listOf(feria, charla)))
            assertEquals(UiState.Success(listOf(feria, charla)), awaitItem())
        }
    }

    @Test
    fun `si el servidor no responde pasa de Loading a Error`() = runTest {
        // Arrange
        coEvery { repository.listar() } returns Result.failure(IllegalStateException("SIN CONEXIÓN"))

        // Act
        viewModel.cargar()

        // Assert
        assertEquals(UiState.Error("SIN CONEXIÓN"), viewModel.estado.value)
    }

    @Test
    fun `si falla una actualizacion se conserva la lista y se avisa`() = runTest {
        // Arrange
        coEvery { repository.listar() } returns Result.success(listOf(feria)) andThen
            Result.failure(IllegalStateException("SIN CONEXIÓN"))
        viewModel.cargar()

        viewModel.mensajes.test {
            // Act
            viewModel.cargar()

            // Assert
            assertEquals("SIN CONEXIÓN", awaitItem())
        }
        assertEquals(UiState.Success(listOf(feria)), viewModel.estado.value)
        assertFalse(viewModel.refrescando.value)
    }

    @Test
    fun `al actualizar con datos se usa el indicador de refresco y no Loading`() = runTest {
        // Arrange
        val segunda = CompletableDeferred<Result<List<EventoDto>>>()
        var llamadas = 0
        coEvery { repository.listar() } coAnswers {
            if (llamadas++ == 0) Result.success(listOf(feria)) else segunda.await()
        }
        viewModel.cargar()

        // Act
        viewModel.cargar()
        val refrescandoDurante = viewModel.refrescando.value
        val estadoDurante = viewModel.estado.value
        segunda.complete(Result.success(listOf(feria, charla)))

        // Assert
        assertEquals(true, refrescandoDurante)
        assertEquals(UiState.Success(listOf(feria)), estadoDurante)
        assertEquals(UiState.Success(listOf(feria, charla)), viewModel.estado.value)
    }

    @Test
    fun `tocar un evento lo marca como activo`() = runTest {
        viewModel.mensajes.test {
            // Act
            viewModel.seleccionarActivo(charla)

            // Assert
            assertEquals("EVENTO ACTIVO: CHARLA MAIPÚ", awaitItem())
        }
        assertEquals(EventoActivo(2, "Charla Maipú"), eventoActivo.eventoActivo.value)
    }

    @Test
    fun `un evento sin id no se puede marcar ni eliminar`() = runTest {
        // Arrange
        val sinId = DatosDePrueba.evento(id = null)

        // Act
        viewModel.seleccionarActivo(sinId)
        viewModel.eliminar(sinId)

        // Assert
        assertNull(eventoActivo.eventoActivo.value)
        coVerify(exactly = 0) { repository.eliminar(any()) }
    }

    @Test
    fun `eliminar el evento activo lo quita de la lista y del evento activo`() = runTest {
        // Arrange
        coEvery { repository.listar() } returns Result.success(listOf(feria, charla))
        coEvery { repository.eliminar(1) } returns Result.success(Unit)
        viewModel.cargar()
        eventoActivo.seleccionar(EventoActivo(1, "Feria Santiago"))

        viewModel.mensajes.test {
            // Act
            viewModel.eliminar(feria)

            // Assert
            assertEquals("EVENTO ELIMINADO", awaitItem())
        }
        assertEquals(UiState.Success(listOf(charla)), viewModel.estado.value)
        assertNull(eventoActivo.eventoActivo.value)
    }

    @Test
    fun `eliminar otro evento no cambia el evento activo`() = runTest {
        // Arrange
        coEvery { repository.eliminar(2) } returns Result.success(Unit)
        eventoActivo.seleccionar(EventoActivo(1, "Feria Santiago"))

        // Act
        viewModel.eliminar(charla)

        // Assert
        assertEquals(1L, eventoActivo.eventoActivo.value?.id)
    }

    @Test
    fun `si eliminar falla se muestra el error y la lista no cambia`() = runTest {
        // Arrange
        coEvery { repository.listar() } returns Result.success(listOf(feria))
        coEvery { repository.eliminar(1) } returns Result.failure(IllegalStateException("ERROR EN EL SERVIDOR"))
        viewModel.cargar()

        viewModel.mensajes.test {
            // Act
            viewModel.eliminar(feria)

            // Assert
            assertEquals("ERROR EN EL SERVIDOR", awaitItem())
        }
        assertEquals(UiState.Success(listOf(feria)), viewModel.estado.value)
    }

    @Test
    fun `si renombraron el evento activo se actualiza su nombre`() = runTest {
        // Arrange
        eventoActivo.seleccionar(EventoActivo(1, "Nombre viejo"))
        coEvery { repository.listar() } returns Result.success(listOf(feria))

        // Act
        viewModel.cargar()

        // Assert
        assertEquals("Feria Santiago", eventoActivo.eventoActivo.value?.nombre)
    }

    @Test
    fun `si el evento activo ya no existe en el servidor se quita y se avisa`() = runTest {
        // Arrange
        eventoActivo.seleccionar(EventoActivo(99, "Evento borrado"))
        coEvery { repository.listar() } returns Result.success(listOf(feria))

        viewModel.mensajes.test {
            // Act
            viewModel.cargar()

            // Assert
            assertEquals("EL EVENTO ACTIVO YA NO EXISTE. ELIGE OTRO", awaitItem())
        }
        assertNull(eventoActivo.eventoActivo.value)
    }
}
