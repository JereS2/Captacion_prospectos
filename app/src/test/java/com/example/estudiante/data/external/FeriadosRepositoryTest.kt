package com.example.estudiante.data.external

import com.example.estudiante.util.DatosDePrueba
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

class FeriadosRepositoryTest {

    private lateinit var api: FeriadosApi
    private lateinit var repository: FeriadosRepository

    private val respuesta2026 = listOf(
        FeriadoDto("2026-12-08", "Inmaculada Concepción"),
        FeriadoDto("2026-01-01", "Año Nuevo"),
        FeriadoDto("2026-06-07", "Asalto y Toma del Morro de Arica", global = false, counties = listOf("CL-AP"))
    )

    @Before
    fun setUp() {
        api = mockk()
        repository = FeriadosRepository(api)
    }

    @Test
    fun `feriados se convierten y ordenan por fecha`() = runTest {
        // Arrange
        coEvery { api.feriados(2026, "CL") } returns respuesta2026

        // Act
        val feriados = repository.feriados(2026).getOrThrow()

        // Assert
        assertEquals(listOf("Año Nuevo", "Asalto y Toma del Morro de Arica", "Inmaculada Concepción"), feriados.map { it.nombre })
        assertEquals(LocalDate.of(2026, 1, 1), feriados.first().fecha)
        assertEquals(false, feriados[1].nacional)
    }

    @Test
    fun `el mismo anio se pide una sola vez por sesion`() = runTest {
        // Arrange
        coEvery { api.feriados(2026, "CL") } returns respuesta2026

        // Act
        repository.feriados(2026)
        repository.feriados(2026)
        repository.feriadoEn(LocalDate.of(2026, 12, 8))

        // Assert
        coVerify(exactly = 1) { api.feriados(2026, "CL") }
    }

    @Test
    fun `forzar vuelve a consultar la API aunque haya cache`() = runTest {
        // Arrange
        coEvery { api.feriados(2026, "CL") } returns respuesta2026
        repository.feriados(2026)

        // Act
        repository.feriados(2026, forzar = true)

        // Assert
        coVerify(exactly = 2) { api.feriados(2026, "CL") }
    }

    @Test
    fun `dos pantallas pidiendo a la vez generan una sola consulta`() = runTest {
        // Arrange: la API tarda en responder
        val respuestaLenta = CompletableDeferred<List<FeriadoDto>>()
        coEvery { api.feriados(2026, "CL") } coAnswers { respuestaLenta.await() }

        // Act
        val primera = async { repository.feriados(2026) }
        val segunda = async { repository.feriados(2026) }
        respuestaLenta.complete(respuesta2026)

        // Assert
        assertEquals(primera.await().getOrThrow(), segunda.await().getOrThrow())
        coVerify(exactly = 1) { api.feriados(any(), any()) }
    }

    @Test
    fun `feriadoEn encuentra el feriado de esa fecha`() = runTest {
        // Arrange
        coEvery { api.feriados(2026, "CL") } returns respuesta2026

        // Act
        val feriado = repository.feriadoEn(LocalDate.of(2026, 12, 8))
        val diaNormal = repository.feriadoEn(LocalDate.of(2026, 12, 9))

        // Assert
        assertEquals("Inmaculada Concepción", feriado?.nombre)
        assertNull(diaNormal)
    }

    @Test
    fun `si la API falla feriadoEn devuelve null en vez de error`() = runTest {
        // Arrange
        coEvery { api.feriados(any(), any()) } throws IOException()

        // Act
        val feriado = repository.feriadoEn(LocalDate.of(2026, 12, 8))

        // Assert
        assertNull(feriado)
    }

    @Test
    fun `cada tipo de error tiene un mensaje claro`() = runTest {
        // Arrange
        coEvery { api.feriados(2020, any()) } throws IOException()
        coEvery { api.feriados(2021, any()) } throws DatosDePrueba.httpError(503)
        coEvery { api.feriados(2022, any()) } throws SerializationException("raro")
        coEvery { api.feriados(2023, any()) } returns listOf(FeriadoDto("no-es-fecha", "X"))
        coEvery { api.feriados(2024, any()) } throws IllegalStateException()

        // Act
        val mensajes = (2020..2024).map { repository.feriados(it).exceptionOrNull()?.message }

        // Assert
        assertEquals(
            listOf(
                "NO SE PUDO CONECTAR CON EL SERVICIO DE FERIADOS. REVISA LA CONEXIÓN A INTERNET",
                "EL SERVICIO DE FERIADOS NO ESTÁ DISPONIBLE (503)",
                "RESPUESTA INESPERADA DEL SERVICIO DE FERIADOS",
                "RESPUESTA INESPERADA DEL SERVICIO DE FERIADOS",
                "NO SE PUDIERON CARGAR LOS FERIADOS"
            ),
            mensajes
        )
    }

    @Test
    fun `un error no queda guardado en la cache`() = runTest {
        // Arrange: falla la primera vez y responde la segunda
        coEvery { api.feriados(2026, "CL") } throws IOException() andThen respuesta2026

        // Act
        val primera = repository.feriados(2026)
        val segunda = repository.feriados(2026)

        // Assert
        assertEquals(true, primera.isFailure)
        assertEquals(3, segunda.getOrThrow().size)
    }
}
