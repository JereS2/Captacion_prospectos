package com.example.estudiante.repository

import com.example.estudiante.remote.ErroresApi
import com.example.estudiante.remote.EventoApi
import com.example.estudiante.util.DatosDePrueba
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class EventoRepositoryTest {

    private lateinit var api: EventoApi
    private lateinit var repository: EventoRepository

    @Before
    fun setUp() {
        api = mockk()
        repository = EventoRepository(api)
    }

    @Test
    fun `listar devuelve los eventos del servidor`() = runTest {
        // Arrange
        val eventos = listOf(DatosDePrueba.evento(1), DatosDePrueba.evento(2))
        coEvery { api.listar() } returns eventos

        // Act
        val resultado = repository.listar()

        // Assert
        assertEquals(eventos, resultado.getOrThrow())
    }

    @Test
    fun `crear, obtener y actualizar se delegan a ms-eventos`() = runTest {
        // Arrange
        val nuevo = DatosDePrueba.evento(id = null)
        val guardado = DatosDePrueba.evento(id = 4)
        coEvery { api.crear(nuevo) } returns guardado
        coEvery { api.obtener(4) } returns guardado
        coEvery { api.actualizar(4, guardado) } returns guardado

        // Act
        val creado = repository.crear(nuevo)
        val obtenido = repository.obtener(4)
        val actualizado = repository.actualizar(4, guardado)

        // Assert
        assertEquals(guardado, creado.getOrThrow())
        assertEquals(guardado, obtenido.getOrThrow())
        assertEquals(guardado, actualizado.getOrThrow())
        coVerify(exactly = 1) { api.crear(nuevo) }
    }

    @Test
    fun `eliminar con 204 es exitoso y con 404 informa que no existe`() = runTest {
        // Arrange
        coEvery { api.eliminar(1) } returns Response.success(204, Unit)
        coEvery { api.eliminar(2) } returns Response.error(404, "".toResponseBody())

        // Act
        val ok = repository.eliminar(1)
        val noExiste = repository.eliminar(2)

        // Assert
        assertTrue(ok.isSuccess)
        assertEquals(ErroresApi.NO_EXISTE, noExiste.exceptionOrNull()?.message)
    }

    @Test
    fun `un 409 en eventos no habla de RUT`() = runTest {
        // Arrange
        coEvery { api.crear(any()) } throws DatosDePrueba.httpError(409)

        // Act
        val resultado = repository.crear(DatosDePrueba.evento(id = null))

        // Assert
        assertEquals("EL EVENTO ENTRA EN CONFLICTO CON DATOS EXISTENTES", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun `sin conexion listar devuelve el mensaje de red`() = runTest {
        // Arrange
        coEvery { api.listar() } throws IOException()

        // Act
        val resultado = repository.listar()

        // Assert
        assertEquals(ErroresApi.SIN_CONEXION, resultado.exceptionOrNull()?.message)
    }
}
