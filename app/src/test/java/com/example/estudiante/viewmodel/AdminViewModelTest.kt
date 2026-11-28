package com.example.estudiante.viewmodel

import app.cash.turbine.test
import com.example.estudiante.repository.EventoActivo
import com.example.estudiante.repository.ProspectoRepository
import com.example.estudiante.repository.ResultadoSincronizacion
import com.example.estudiante.util.EventoActivoFalso
import com.example.estudiante.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class AdminViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: ProspectoRepository
    private lateinit var eventoActivo: EventoActivoFalso
    private val pendientesEnRoom = MutableStateFlow(0)
    private lateinit var viewModel: AdminViewModel

    @Before
    fun setUp() {
        repository = mockk()
        every { repository.contarPendientes() } returns pendientesEnRoom
        eventoActivo = EventoActivoFalso(EventoActivo(4, "Feria Puente Alto"))
        viewModel = AdminViewModel(repository, eventoActivo)
    }

    @Test
    fun `el contador de pendientes sigue lo que hay en Room`() = runTest {
        viewModel.pendientes.test {
            // Assert
            assertEquals(0, awaitItem())

            // Act
            pendientesEnRoom.value = 3

            // Assert
            assertEquals(3, awaitItem())
        }
    }

    @Test
    fun `sincronizar con exito informa cuantos cupones se enviaron`() = runTest {
        // Arrange
        coEvery { repository.sincronizarPendientes() } returns Result.success(ResultadoSincronizacion(3, 3, emptyList()))

        viewModel.mensajes.test {
            // Act
            viewModel.sincronizarPendientes()

            // Assert
            assertEquals("3 CUPÓN(ES) SINCRONIZADO(S)", awaitItem())
        }
        assertFalse(viewModel.sincronizando.value)
    }

    @Test
    fun `sin pendientes avisa que no hay nada que enviar`() = runTest {
        // Arrange
        coEvery { repository.sincronizarPendientes() } returns Result.success(ResultadoSincronizacion(0, 0, emptyList()))

        viewModel.mensajes.test {
            // Act
            viewModel.sincronizarPendientes()

            // Assert
            assertEquals("NO HAY CUPONES PENDIENTES", awaitItem())
        }
    }

    @Test
    fun `con rechazados muestra el resumen y el primer motivo`() = runTest {
        // Arrange
        coEvery { repository.sincronizarPendientes() } returns Result.success(
            ResultadoSincronizacion(3, 2, listOf("19876543-0: ESTE RUT YA ESTÁ REGISTRADO"))
        )

        viewModel.mensajes.test {
            // Act
            viewModel.sincronizarPendientes()

            // Assert
            assertEquals("2 SINCRONIZADO(S), 1 RECHAZADO(S). 19876543-0: ESTE RUT YA ESTÁ REGISTRADO", awaitItem())
        }
    }

    @Test
    fun `con el servidor caido muestra el error de conexion`() = runTest {
        // Arrange
        coEvery { repository.sincronizarPendientes() } returns Result.failure(IllegalStateException("SIN CONEXIÓN"))

        viewModel.mensajes.test {
            // Act
            viewModel.sincronizarPendientes()

            // Assert
            assertEquals("SIN CONEXIÓN", awaitItem())
        }
    }

    @Test
    fun `mientras sincroniza no se puede iniciar otra sincronizacion`() = runTest {
        // Arrange
        val respuesta = CompletableDeferred<Result<ResultadoSincronizacion>>()
        coEvery { repository.sincronizarPendientes() } coAnswers { respuesta.await() }

        // Act
        viewModel.sincronizarPendientes()
        val durante = viewModel.sincronizando.value
        viewModel.sincronizarPendientes()
        respuesta.complete(Result.success(ResultadoSincronizacion(1, 1, emptyList())))

        // Assert
        assertTrue(durante)
        assertFalse(viewModel.sincronizando.value)
        coVerify(exactly = 1) { repository.sincronizarPendientes() }
    }

    @Test
    fun `quitar el evento activo lo deja vacio y avisa`() = runTest {
        viewModel.mensajes.test {
            // Act
            viewModel.quitarEventoActivo()

            // Assert
            assertEquals("LOS PRÓXIMOS CUPONES SE GUARDARÁN SIN EVENTO", awaitItem())
        }
        assertNull(viewModel.eventoActivo.value)
    }
}
