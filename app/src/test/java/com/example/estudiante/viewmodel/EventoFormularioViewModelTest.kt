package com.example.estudiante.viewmodel

import app.cash.turbine.test
import com.example.estudiante.data.external.Feriado
import com.example.estudiante.data.external.FeriadosRepository
import com.example.estudiante.remote.dto.EstadoEvento
import com.example.estudiante.remote.dto.EventoDto
import com.example.estudiante.remote.dto.TipoEvento
import com.example.estudiante.repository.EventoActivo
import com.example.estudiante.repository.EventoRepository
import com.example.estudiante.util.DatosDePrueba
import com.example.estudiante.util.EventoActivoFalso
import com.example.estudiante.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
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

class EventoFormularioViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: EventoRepository
    private lateinit var feriados: FeriadosRepository
    private lateinit var eventoActivo: EventoActivoFalso

    private val inmaculada = Feriado(LocalDate.of(2026, 12, 8), "Inmaculada Concepción", true)

    @Before
    fun setUp() {
        repository = mockk()
        feriados = mockk()
        coEvery { feriados.feriadoEn(any()) } returns null
        coEvery { feriados.feriadoEn(inmaculada.fecha) } returns inmaculada
        eventoActivo = EventoActivoFalso()
    }

    private fun nuevo() = EventoFormularioViewModel(null, repository, eventoActivo, feriados)

    private fun EventoFormularioViewModel.llenarValido() {
        onNombreChange("  Feria Duoc Puente Alto ")
        onEstablecimientoChange("Mall Plaza Tobalaba")
        onComunaChange("Puente Alto")
        onFechaChange(LocalDate.of(2026, 12, 15))
        onTipoChange(TipoEvento.FERIA)
    }

    // ---------- Crear ----------

    @Test
    fun `un evento nuevo no necesita cargar nada`() {
        // Act
        val viewModel = nuevo()

        // Assert
        assertTrue(viewModel.esNuevo)
        assertEquals(UiState.Success(Unit), viewModel.carga.value)
    }

    @Test
    fun `formulario vacio marca todos los campos obligatorios`() {
        // Arrange
        val viewModel = nuevo()

        // Act
        val valido = viewModel.validar()

        // Assert
        assertFalse(valido)
        with(viewModel.formulario.value.errores) {
            assertEquals("NO PUEDE ESTAR VACÍO", nombre)
            assertEquals("NO PUEDE ESTAR VACÍO", establecimiento)
            assertEquals("NO PUEDE ESTAR VACÍO", comuna)
            assertEquals("DEBE SELECCIONAR FECHA", fecha)
            assertEquals("DEBE SELECCIONAR UN TIPO", tipo)
        }
    }

    @Test
    fun `nombre y comuna muy cortos no son validos`() {
        // Arrange
        val viewModel = nuevo().apply { llenarValido() }
        viewModel.onNombreChange("Fe")
        viewModel.onComunaChange("PA")

        // Act
        viewModel.validar()

        // Assert
        assertEquals("NOMBRE MUY CORTO", viewModel.formulario.value.errores.nombre)
        assertEquals("COMUNA NO VÁLIDA", viewModel.formulario.value.errores.comuna)
    }

    @Test
    fun `los textos se cortan al largo que acepta ms-eventos`() {
        // Arrange
        val viewModel = nuevo()

        // Act
        viewModel.onNombreChange("x".repeat(150))
        viewModel.onEstablecimientoChange("y".repeat(150))
        viewModel.onComunaChange("z".repeat(80))

        // Assert
        with(viewModel.formulario.value) {
            assertEquals(120, nombre.length)
            assertEquals(120, establecimiento.length)
            assertEquals(60, comuna.length)
        }
    }

    @Test
    fun `corregir un campo borra su error`() {
        // Arrange
        val viewModel = nuevo()
        viewModel.validar()

        // Act
        viewModel.onTipoChange(TipoEvento.COLEGIO)
        viewModel.onFechaChange(LocalDate.of(2026, 12, 15))

        // Assert
        assertNull(viewModel.formulario.value.errores.tipo)
        assertNull(viewModel.formulario.value.errores.fecha)
    }

    @Test
    fun `guardar un evento nuevo lo crea con textos limpios y estado PLANIFICADO`() = runTest {
        // Arrange
        val viewModel = nuevo().apply { llenarValido() }
        val enviado = slot<EventoDto>()
        coEvery { repository.crear(capture(enviado)) } returns Result.success(DatosDePrueba.evento(id = 4))
        var mensaje: String? = null

        // Act
        viewModel.guardar { mensaje = it }

        // Assert
        assertEquals("EVENTO CREADO", mensaje)
        assertEquals("Feria Duoc Puente Alto", enviado.captured.nombre)
        assertEquals("2026-12-15", enviado.captured.fecha)
        assertEquals(EstadoEvento.PLANIFICADO, enviado.captured.estado)
        assertFalse(viewModel.guardando.value)
    }

    @Test
    fun `guardar con datos invalidos no llama al servidor`() = runTest {
        // Arrange
        val viewModel = nuevo()

        // Act
        viewModel.guardar { }

        // Assert
        coVerify(exactly = 0) { repository.crear(any()) }
    }

    @Test
    fun `si el servidor rechaza el evento se muestra el error y no se cierra`() = runTest {
        // Arrange
        val viewModel = nuevo().apply { llenarValido() }
        coEvery { repository.crear(any()) } returns Result.failure(IllegalStateException("SIN CONEXIÓN"))
        var cerro = false

        viewModel.mensajes.test {
            // Act
            viewModel.guardar { cerro = true }

            // Assert
            assertEquals("SIN CONEXIÓN", awaitItem())
        }
        assertFalse(cerro)
    }

    @Test
    fun `doble toque en Guardar crea un solo evento`() = runTest {
        // Arrange
        val viewModel = nuevo().apply { llenarValido() }
        val respuesta = CompletableDeferred<Result<EventoDto>>()
        coEvery { repository.crear(any()) } coAnswers { respuesta.await() }

        // Act
        viewModel.guardar { }
        viewModel.guardar { }
        respuesta.complete(Result.success(DatosDePrueba.evento(id = 4)))

        // Assert
        coVerify(exactly = 1) { repository.crear(any()) }
    }

    // ---------- Editar ----------

    @Test
    fun `al editar se carga el evento en el formulario`() {
        // Arrange
        coEvery { repository.obtener(1) } returns Result.success(DatosDePrueba.evento(id = 1, fecha = "2026-10-15"))

        // Act
        val viewModel = EventoFormularioViewModel(1, repository, eventoActivo, feriados)

        // Assert
        assertFalse(viewModel.esNuevo)
        assertEquals(UiState.Success(Unit), viewModel.carga.value)
        with(viewModel.formulario.value) {
            assertEquals("Feria Vocacional Santiago", nombre)
            assertEquals(LocalDate.of(2026, 10, 15), fecha)
            assertEquals(EstadoEvento.EN_CURSO, estado)
        }
    }

    @Test
    fun `si no se puede cargar el evento se muestra Error`() {
        // Arrange
        coEvery { repository.obtener(1) } returns Result.failure(IllegalStateException("EL REGISTRO NO EXISTE"))

        // Act
        val viewModel = EventoFormularioViewModel(1, repository, eventoActivo, feriados)

        // Assert
        assertEquals(UiState.Error("EL REGISTRO NO EXISTE"), viewModel.carga.value)
    }

    @Test
    fun `un evento sin estado se edita como PLANIFICADO`() {
        // Arrange
        coEvery { repository.obtener(1) } returns Result.success(DatosDePrueba.evento(id = 1, estado = null))

        // Act
        val viewModel = EventoFormularioViewModel(1, repository, eventoActivo, feriados)

        // Assert
        assertEquals(EstadoEvento.PLANIFICADO, viewModel.formulario.value.estado)
    }

    @Test
    fun `guardar la edicion actualiza el nombre del evento activo`() = runTest {
        // Arrange
        eventoActivo.seleccionar(EventoActivo(1, "Feria Vocacional Santiago"))
        coEvery { repository.obtener(1) } returns Result.success(DatosDePrueba.evento(id = 1))
        coEvery { repository.actualizar(1, any()) } returns
            Result.success(DatosDePrueba.evento(id = 1, nombre = "Feria Vocacional 2027"))
        val viewModel = EventoFormularioViewModel(1, repository, eventoActivo, feriados)
        viewModel.onNombreChange("Feria Vocacional 2027")
        viewModel.onEstadoChange(EstadoEvento.FINALIZADO)
        var mensaje: String? = null

        // Act
        viewModel.guardar { mensaje = it }

        // Assert
        assertEquals("EVENTO ACTUALIZADO", mensaje)
        assertEquals("Feria Vocacional 2027", eventoActivo.eventoActivo.value?.nombre)
        coVerify { repository.actualizar(1, match { it.estado == EstadoEvento.FINALIZADO }) }
    }

    // ---------- Aviso de feriado (API externa) ----------

    @Test
    fun `elegir una fecha feriado muestra el aviso`() {
        // Arrange
        val viewModel = nuevo()

        // Act
        viewModel.onFechaChange(inmaculada.fecha)

        // Assert
        assertEquals("Inmaculada Concepción", viewModel.feriado.value?.nombre)
    }

    @Test
    fun `cambiar a un dia normal quita el aviso`() {
        // Arrange
        val viewModel = nuevo()
        viewModel.onFechaChange(inmaculada.fecha)

        // Act
        viewModel.onFechaChange(LocalDate.of(2026, 12, 9))

        // Assert
        assertNull(viewModel.feriado.value)
    }

    @Test
    fun `el aviso de feriado no impide guardar`() = runTest {
        // Arrange
        val viewModel = nuevo().apply { llenarValido() }
        viewModel.onFechaChange(inmaculada.fecha)
        coEvery { repository.crear(any()) } returns Result.success(DatosDePrueba.evento(id = 5))
        var guardo = false

        // Act
        viewModel.guardar { guardo = true }

        // Assert
        assertTrue(guardo)
    }

    @Test
    fun `al editar un evento en feriado el aviso aparece al cargar`() {
        // Arrange
        coEvery { repository.obtener(1) } returns Result.success(DatosDePrueba.evento(id = 1, fecha = "2026-12-08"))

        // Act
        val viewModel = EventoFormularioViewModel(1, repository, eventoActivo, feriados)

        // Assert
        assertEquals(inmaculada, viewModel.feriado.value)
    }
}
