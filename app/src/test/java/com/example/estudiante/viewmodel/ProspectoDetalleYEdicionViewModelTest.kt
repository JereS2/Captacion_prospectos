package com.example.estudiante.viewmodel

import app.cash.turbine.test
import com.example.estudiante.remote.ApiException
import com.example.estudiante.remote.dto.ProspectoDto
import com.example.estudiante.repository.ProspectoRepository
import com.example.estudiante.util.DatosDePrueba
import com.example.estudiante.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ProspectoDetalleYEdicionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: ProspectoRepository
    private val id = DatosDePrueba.ID
    private val camila = DatosDePrueba.prospecto()

    @Before
    fun setUp() {
        repository = mockk()
    }

    // ---------- Detalle ----------

    @Test
    fun `detalle pasa de Loading a Success`() = runTest {
        // Arrange
        val respuesta = CompletableDeferred<Result<ProspectoDto>>()
        coEvery { repository.obtenerRemoto(id) } coAnswers { respuesta.await() }
        val viewModel = ProspectoDetalleViewModel(id, repository)

        viewModel.estado.test {
            // Act
            viewModel.cargar()

            // Assert
            assertEquals(UiState.Loading, awaitItem())
            respuesta.complete(Result.success(camila))
            assertEquals(UiState.Success(camila), awaitItem())
        }
    }

    @Test
    fun `detalle de un prospecto borrado muestra Error`() = runTest {
        // Arrange
        coEvery { repository.obtenerRemoto(id) } returns Result.failure(IllegalStateException("EL REGISTRO NO EXISTE"))
        val viewModel = ProspectoDetalleViewModel(id, repository)

        // Act
        viewModel.cargar()

        // Assert
        assertEquals(UiState.Error("EL REGISTRO NO EXISTE"), viewModel.estado.value)
    }

    @Test
    fun `al volver de editar, si falla la recarga se conservan los datos`() = runTest {
        // Arrange
        coEvery { repository.obtenerRemoto(id) } returns Result.success(camila) andThen
            Result.failure(IllegalStateException("SIN CONEXIÓN"))
        val viewModel = ProspectoDetalleViewModel(id, repository)
        viewModel.cargar()

        viewModel.mensajes.test {
            // Act
            viewModel.cargar()

            // Assert
            assertEquals("SIN CONEXIÓN", awaitItem())
        }
        assertEquals(UiState.Success(camila), viewModel.estado.value)
    }

    @Test
    fun `eliminar confirmado borra en el servidor y cierra la pantalla`() = runTest {
        // Arrange
        coEvery { repository.eliminarRemoto(id) } returns Result.success(Unit)
        val viewModel = ProspectoDetalleViewModel(id, repository)
        var cerro = false

        // Act
        viewModel.eliminar { cerro = true }

        // Assert
        assertTrue(cerro)
        assertFalse(viewModel.eliminando.value)
        coVerify(exactly = 1) { repository.eliminarRemoto(id) }
    }

    @Test
    fun `si eliminar falla se avisa y la pantalla sigue abierta`() = runTest {
        // Arrange
        coEvery { repository.eliminarRemoto(id) } returns Result.failure(IllegalStateException("ERROR EN EL SERVIDOR"))
        val viewModel = ProspectoDetalleViewModel(id, repository)
        var cerro = false

        viewModel.mensajes.test {
            // Act
            viewModel.eliminar { cerro = true }

            // Assert
            assertEquals("ERROR EN EL SERVIDOR", awaitItem())
        }
        assertFalse(cerro)
    }

    @Test
    fun `doble toque en eliminar llama una sola vez`() = runTest {
        // Arrange
        val respuesta = CompletableDeferred<Result<Unit>>()
        coEvery { repository.eliminarRemoto(id) } coAnswers { respuesta.await() }
        val viewModel = ProspectoDetalleViewModel(id, repository)

        // Act
        viewModel.eliminar { }
        viewModel.eliminar { }
        respuesta.complete(Result.success(Unit))

        // Assert
        coVerify(exactly = 1) { repository.eliminarRemoto(id) }
    }

    // ---------- Edición ----------

    @Test
    fun `la edicion carga el prospecto en el formulario`() {
        // Arrange
        coEvery { repository.obtenerRemoto(id) } returns Result.success(camila)

        // Act
        val viewModel = ProspectoEditarViewModel(id, repository)

        // Assert
        assertEquals(UiState.Success(Unit), viewModel.carga.value)
        assertEquals("Rojas Fuentes", viewModel.estado.value.apellidos)
        assertEquals("20456789-1", viewModel.estado.value.rut)
    }

    @Test
    fun `si no se puede cargar la edicion se muestra Error`() {
        // Arrange
        coEvery { repository.obtenerRemoto(id) } returns Result.failure(IllegalStateException("SIN CONEXIÓN"))

        // Act
        val viewModel = ProspectoEditarViewModel(id, repository)

        // Assert
        assertEquals(UiState.Error("SIN CONEXIÓN"), viewModel.carga.value)
    }

    @Test
    fun `guardar cambios validos envia el PUT y cierra`() = runTest {
        // Arrange
        coEvery { repository.obtenerRemoto(id) } returns Result.success(camila)
        val enviado = slot<ProspectoDto>()
        coEvery { repository.actualizarRemoto(id, capture(enviado)) } returns Result.success(camila)
        val viewModel = ProspectoEditarViewModel(id, repository)
        viewModel.onComunaChange("Providencia")
        var cerro = false

        // Act
        viewModel.guardar { cerro = true }

        // Assert
        assertTrue(cerro)
        assertEquals("Providencia", enviado.captured.comuna)
        assertEquals(camila.fechaCaptura, enviado.captured.fechaCaptura)
        assertFalse(viewModel.guardando.value)
    }

    @Test
    fun `la edicion usa las mismas validaciones del kiosco`() = runTest {
        // Arrange
        coEvery { repository.obtenerRemoto(id) } returns Result.success(camila)
        val viewModel = ProspectoEditarViewModel(id, repository)
        viewModel.onRutChange("20456789-2")

        viewModel.mensajes.test {
            // Act
            viewModel.guardar { }

            // Assert
            assertEquals("REVISA LOS CAMPOS MARCADOS EN ROJO", awaitItem())
        }
        assertEquals("RUT INVÁLIDO", viewModel.estado.value.errores.rut)
        coVerify(exactly = 0) { repository.actualizarRemoto(any(), any()) }
    }

    @Test
    fun `RUT ya registrado muestra el mensaje del 409`() = runTest {
        // Arrange
        coEvery { repository.obtenerRemoto(id) } returns Result.success(camila)
        coEvery { repository.actualizarRemoto(id, any()) } returns
            Result.failure(ApiException("ESTE RUT YA ESTÁ REGISTRADO", 409))
        val viewModel = ProspectoEditarViewModel(id, repository)
        var cerro = false

        viewModel.mensajes.test {
            // Act
            viewModel.guardar { cerro = true }

            // Assert
            assertEquals("ESTE RUT YA ESTÁ REGISTRADO", awaitItem())
        }
        assertFalse(cerro)
    }

    @Test
    fun `no se puede guardar antes de que termine la carga`() = runTest {
        // Arrange
        coEvery { repository.obtenerRemoto(id) } coAnswers { CompletableDeferred<Result<ProspectoDto>>().await() }
        val viewModel = ProspectoEditarViewModel(id, repository)

        // Act
        viewModel.guardar { }

        // Assert
        coVerify(exactly = 0) { repository.actualizarRemoto(any(), any()) }
    }
}
