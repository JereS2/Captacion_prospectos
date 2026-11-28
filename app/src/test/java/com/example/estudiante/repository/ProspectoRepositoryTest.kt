package com.example.estudiante.repository

import app.cash.turbine.test
import com.example.estudiante.model.Estudiante
import com.example.estudiante.model.EstudianteDao
import com.example.estudiante.remote.ApiException
import com.example.estudiante.remote.ErroresApi
import com.example.estudiante.remote.ProspectoApi
import com.example.estudiante.remote.dto.ApiErrorDto
import com.example.estudiante.remote.dto.BatchResultadoDto
import com.example.estudiante.remote.dto.CarreraReporteDto
import com.example.estudiante.remote.dto.ProspectoDto
import com.example.estudiante.remote.dto.RechazoDto
import com.example.estudiante.util.DatosDePrueba
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class ProspectoRepositoryTest {

    private lateinit var dao: EstudianteDao
    private lateinit var api: ProspectoApi
    private lateinit var repository: ProspectoRepository

    @Before
    fun setUp() {
        dao = mockk(relaxUnitFun = true)
        api = mockk()
        repository = ProspectoRepository(dao, api)
    }

    private fun lote(recibidos: Int, rechazados: List<RechazoDto> = emptyList()) =
        BatchResultadoDto(recibidos, recibidos - rechazados.size, 0, rechazados)

    // ---------- Local ----------

    @Test
    fun `insertar guarda el cupon en Room`() = runTest {
        // Arrange
        val estudiante = DatosDePrueba.estudiante()

        // Act
        repository.insertar(estudiante)

        // Assert
        coVerify(exactly = 1) { dao.insertar(estudiante) }
    }

    @Test
    fun `obtener y eliminar usan la base de datos local`() = runTest {
        // Arrange
        val estudiante = DatosDePrueba.estudiante()
        coEvery { dao.obtenerEstudiantes() } returns listOf(estudiante)

        // Act
        val lista = repository.obtenerEstudiantes()
        repository.eliminar(estudiante)

        // Assert
        assertEquals(listOf(estudiante), lista)
        coVerify { dao.eliminar(estudiante) }
    }

    @Test
    fun `contarPendientes emite la cantidad de cupones PENDIENTES`() = runTest {
        // Arrange
        every { dao.contarPorEstado(Estudiante.ESTADO_PENDIENTE) } returns flowOf(3, 0)

        // Act + Assert (Turbine recibe cada valor del Flow en orden)
        repository.contarPendientes().test {
            assertEquals(3, awaitItem())
            assertEquals(0, awaitItem())
            awaitComplete()
        }
    }

    // ---------- Sincronizar un cupón ----------

    @Test
    fun `sincronizar con servidor disponible marca el cupon SINCRONIZADO`() = runTest {
        // Arrange
        val estudiante = DatosDePrueba.estudiante()
        coEvery { api.sincronizar(any()) } returns lote(1)

        // Act
        val resultado = repository.sincronizar(estudiante)

        // Assert
        assertEquals(ResultadoSincronizacion(1, 1, emptyList()), resultado.getOrThrow())
        coVerify { dao.actualizarEstado(listOf(estudiante.id), Estudiante.ESTADO_SINCRONIZADO) }
    }

    @Test
    fun `sincronizar envia el cupon convertido al formato del servidor`() = runTest {
        // Arrange
        val enviado = slot<List<ProspectoDto>>()
        coEvery { api.sincronizar(capture(enviado)) } returns lote(1)

        // Act
        repository.sincronizar(DatosDePrueba.estudiante(apellidos = "Rojas Fuentes"))

        // Assert
        val dto = enviado.captured.single()
        assertEquals("Rojas", dto.apellidoPaterno)
        assertEquals("Fuentes", dto.apellidoMaterno)
        assertEquals(listOf("Ingeniería en Informática"), dto.carreras)
        assertEquals(1L, dto.eventoId)
    }

    @Test
    fun `sincronizar sin conexion devuelve error y el cupon sigue PENDIENTE`() = runTest {
        // Arrange
        coEvery { api.sincronizar(any()) } throws IOException("sin red")

        // Act
        val resultado = repository.sincronizar(DatosDePrueba.estudiante())

        // Assert
        assertTrue(resultado.isFailure)
        assertEquals(ErroresApi.SIN_CONEXION, resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { dao.actualizarEstado(any(), any()) }
    }

    @Test
    fun `cupon rechazado por RUT repetido queda RECHAZADO con mensaje claro`() = runTest {
        // Arrange
        val estudiante = DatosDePrueba.estudiante()
        coEvery { api.sincronizar(any()) } returns lote(
            1, listOf(RechazoDto(0, estudiante.id, "20456789-1", "Ya existe un prospecto con RUT 20456789-1"))
        )

        // Act
        val resultado = repository.sincronizar(estudiante).getOrThrow()

        // Assert
        assertEquals(0, resultado.sincronizados)
        assertEquals(listOf("20456789-1: ${ErroresApi.RUT_DUPLICADO}"), resultado.rechazados)
        coVerify { dao.actualizarEstado(listOf(estudiante.id), Estudiante.ESTADO_RECHAZADO) }
        coVerify(exactly = 0) { dao.actualizarEstado(any(), Estudiante.ESTADO_SINCRONIZADO) }
    }

    // ---------- Sincronizar pendientes (POST /batch) ----------

    @Test
    fun `sin pendientes no se llama al servidor`() = runTest {
        // Arrange
        coEvery { dao.obtenerPorEstado(Estudiante.ESTADO_PENDIENTE) } returns emptyList()

        // Act
        val resultado = repository.sincronizarPendientes()

        // Assert
        assertEquals(ResultadoSincronizacion(0, 0, emptyList()), resultado.getOrThrow())
        coVerify(exactly = 0) { api.sincronizar(any()) }
    }

    @Test
    fun `lote mixto marca aceptados y rechazados por separado`() = runTest {
        // Arrange: el segundo cupón viene sin id en el rechazo, se identifica por su posición
        val a = DatosDePrueba.estudiante(id = "a")
        val b = DatosDePrueba.estudiante(id = "b", rut = "19876543-0")
        val c = DatosDePrueba.estudiante(id = "c", rut = "21345678-4")
        coEvery { dao.obtenerPorEstado(Estudiante.ESTADO_PENDIENTE) } returns listOf(a, b, c)
        coEvery { api.sincronizar(any()) } returns lote(
            3, listOf(RechazoDto(indice = 1, id = null, rut = null, motivo = "celular: debe tener 9 dígitos"))
        )

        // Act
        val resultado = repository.sincronizarPendientes().getOrThrow()

        // Assert
        assertEquals(ResultadoSincronizacion(3, 2, listOf("CELULAR: DEBE TENER 9 DÍGITOS")), resultado)
        coVerify { dao.actualizarEstado(listOf("a", "c"), Estudiante.ESTADO_SINCRONIZADO) }
        coVerify { dao.actualizarEstado(listOf("b"), Estudiante.ESTADO_RECHAZADO) }
    }

    @Test
    fun `mas de 500 pendientes se envian en varios lotes y se suman los resultados`() = runTest {
        // Arrange
        val pendientes = (1..501).map { DatosDePrueba.estudiante(id = "id-$it") }
        coEvery { dao.obtenerPorEstado(Estudiante.ESTADO_PENDIENTE) } returns pendientes
        val lotes = mutableListOf<List<ProspectoDto>>()
        coEvery { api.sincronizar(capture(lotes)) } answers { lote(firstArg<List<ProspectoDto>>().size) }

        // Act
        val resultado = repository.sincronizarPendientes().getOrThrow()

        // Assert
        assertEquals(listOf(500, 1), lotes.map { it.size })
        assertEquals(ResultadoSincronizacion(501, 501, emptyList()), resultado)
    }

    @Test
    fun `si se cae la conexion en un lote se informa el error`() = runTest {
        // Arrange
        val pendientes = (1..501).map { DatosDePrueba.estudiante(id = "id-$it") }
        coEvery { dao.obtenerPorEstado(Estudiante.ESTADO_PENDIENTE) } returns pendientes
        coEvery { api.sincronizar(any()) } returns lote(500) andThenThrows IOException("se cortó")

        // Act
        val resultado = repository.sincronizarPendientes()

        // Assert: el primer lote alcanzó a quedar SINCRONIZADO, el error se informa igual
        assertEquals(ErroresApi.SIN_CONEXION, resultado.exceptionOrNull()?.message)
        coVerify(exactly = 1) { dao.actualizarEstado(any(), Estudiante.ESTADO_SINCRONIZADO) }
    }

    // ---------- Administración remota ----------

    @Test
    fun `listarRemotos filtra por evento en el servidor`() = runTest {
        // Arrange
        coEvery { api.listar(2L) } returns listOf(DatosDePrueba.prospecto(eventoId = 2L))

        // Act
        val resultado = repository.listarRemotos(2L)

        // Assert
        assertEquals(2L, resultado.getOrThrow().single().eventoId)
    }

    @Test
    fun `actualizar con RUT ya registrado devuelve ESTE RUT YA ESTA REGISTRADO`() = runTest {
        // Arrange: el servidor responde 409 Conflict
        coEvery { api.actualizar(any(), any()) } throws DatosDePrueba.httpError(
            409, ApiErrorDto(409, "Conflict", "Ya existe un prospecto con RUT 19876543-0")
        )

        // Act
        val resultado = repository.actualizarRemoto(DatosDePrueba.ID, DatosDePrueba.prospecto())

        // Assert
        val error = resultado.exceptionOrNull() as ApiException
        assertEquals("ESTE RUT YA ESTÁ REGISTRADO", error.message)
        assertEquals(409, error.codigo)
    }

    @Test
    fun `actualizar correctamente devuelve el prospecto del servidor`() = runTest {
        // Arrange
        val actualizado = DatosDePrueba.prospecto(nombre = "Camila Andrea")
        coEvery { api.actualizar(DatosDePrueba.ID, any()) } returns actualizado

        // Act
        val resultado = repository.actualizarRemoto(DatosDePrueba.ID, DatosDePrueba.prospecto())

        // Assert
        assertEquals(actualizado, resultado.getOrThrow())
    }

    @Test
    fun `obtener un prospecto que no existe devuelve mensaje de no encontrado`() = runTest {
        // Arrange
        coEvery { api.obtener("x") } throws DatosDePrueba.httpError(404)

        // Act
        val resultado = repository.obtenerRemoto("x")

        // Assert
        assertEquals(ErroresApi.NO_EXISTE, resultado.exceptionOrNull()?.message)
    }

    @Test
    fun `eliminar con respuesta 204 es exitoso`() = runTest {
        // Arrange
        coEvery { api.eliminar(DatosDePrueba.ID) } returns Response.success(204, Unit)

        // Act
        val resultado = repository.eliminarRemoto(DatosDePrueba.ID)

        // Assert
        assertTrue(resultado.isSuccess)
    }

    @Test
    fun `eliminar con error del servidor devuelve el mensaje de error`() = runTest {
        // Arrange
        coEvery { api.eliminar(any()) } returns Response.error(500, "".toResponseBody())

        // Act
        val resultado = repository.eliminarRemoto(DatosDePrueba.ID)

        // Assert
        assertEquals(ErroresApi.ERROR_SERVIDOR, resultado.exceptionOrNull()?.message)
    }

    @Test
    fun `reporte de carreras pide el conteo al servidor`() = runTest {
        // Arrange
        val filas = listOf(CarreraReporteDto("Ingeniería en Informática", 5, 2))
        coEvery { api.reporteCarreras(null) } returns filas

        // Act
        val resultado = repository.reporteCarreras(null)

        // Assert
        assertEquals(filas, resultado.getOrThrow())
    }
}
