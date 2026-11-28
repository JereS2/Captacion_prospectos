package com.example.estudiante.view.admin

import android.app.DatePickerDialog
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.estudiante.Rutas
import com.example.estudiante.remote.dto.EstadoEvento
import com.example.estudiante.remote.dto.EventoDto
import com.example.estudiante.remote.dto.TipoEvento
import com.example.estudiante.repository.EventoActivo
import com.example.estudiante.repository.ResultadoSincronizacion
import com.example.estudiante.util.DatosDePrueba
import com.example.estudiante.util.PruebaPantallaAdmin
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.slot
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.robolectric.shadows.ShadowDialog

class PantallasAdminEventosTest : PruebaPantallaAdmin() {

    // ---------- Panel de administración ----------

    @Test
    fun `el panel muestra que no hay evento activo y los cupones pendientes`() {
        // Arrange
        pendientes.value = 2

        // Act
        montar()

        // Assert
        compose.onNodeWithText("Ninguno: los cupones se guardan sin evento").assertExists()
        compose.onNodeWithText("Elegir evento").assertExists()
        compose.onNodeWithText("Hay 2 cupones guardados solo en este equipo.").assertExists()
    }

    @Test
    fun `el texto de pendientes cambia segun la cantidad`() {
        // Arrange
        montar()

        // Assert
        compose.onNodeWithText("Todos los cupones de este equipo están en el servidor.").assertExists()

        // Act
        pendientes.value = 1

        // Assert
        compose.onNodeWithText("Hay 1 cupón guardado solo en este equipo.").assertExists()
    }

    @Test
    fun `sincronizar pendientes muestra el resultado en un snackbar`() {
        // Arrange
        coEvery { prospectos.sincronizarPendientes() } returns Result.success(ResultadoSincronizacion(2, 2, emptyList()))
        montar()

        // Act
        compose.onNodeWithText("Sincronizar pendientes").performClick()

        // Assert
        esperarTexto("2 CUPÓN(ES) SINCRONIZADO(S)")
    }

    @Test
    fun `mientras sincroniza el boton se deshabilita`() {
        // Arrange
        val respuesta = CompletableDeferred<Result<ResultadoSincronizacion>>()
        coEvery { prospectos.sincronizarPendientes() } coAnswers { respuesta.await() }
        montar()

        // Act
        compose.onNodeWithText("Sincronizar pendientes").performClick()

        // Assert
        compose.onNodeWithText("Sincronizando...").assertIsNotEnabled()
        respuesta.complete(Result.success(ResultadoSincronizacion(0, 0, emptyList())))
    }

    @Test
    fun `con evento activo se puede cambiar o quitar`() {
        // Arrange
        eventoActivo.seleccionar(EventoActivo(1, "Feria Vocacional Santiago"))
        montar()

        // Act
        compose.onNodeWithText("Quitar").performClick()

        // Assert
        compose.onNodeWithText("Ninguno: los cupones se guardan sin evento").assertExists()
        assertNull(eventoActivo.eventoActivo.value)
    }

    @Test
    fun `el menu del panel navega a cada seccion`() {
        // Arrange
        montar()
        val destinos = mapOf(
            "Ferias y colegios: crear, editar y elegir el activo" to Rutas.EVENTOS,
            "Cupones recibidos por el servidor" to Rutas.PROSPECTOS,
            "Carreras más elegidas por los interesados" to Rutas.REPORTE,
            "Feriados de Chile para planificar eventos" to Rutas.FERIADOS
        )

        destinos.forEach { (opcion, ruta) ->
            // Act
            compose.onNodeWithText(opcion).performScrollTo().performClick()

            // Assert
            assertEquals(ruta, rutaActual)
            compose.onNodeWithContentDescription("Volver").performClick()
            assertEquals(Rutas.ADMIN, rutaActual)
        }
    }

    // ---------- Lista de eventos ----------

    @Test
    fun `la lista muestra los eventos con su fecha, tipo y estado`() {
        // Act
        montar(Rutas.EVENTOS)

        // Assert
        compose.onNodeWithText("Feria Vocacional Santiago").assertExists()
        compose.onNodeWithText("Charla Liceo Maipú").assertExists()
        compose.onNodeWithText("15/10/2026", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `tocar un evento lo marca como activo`() {
        // Arrange
        montar(Rutas.EVENTOS)

        // Act
        compose.onNodeWithText("Charla Liceo Maipú").performClick()

        // Assert
        esperarTexto("EVENTO ACTIVO: CHARLA LICEO MAIPÚ")
        compose.onNodeWithContentDescription("Evento activo", useUnmergedTree = true).assertExists()
        assertEquals(2L, eventoActivo.eventoActivo.value?.id)
    }

    @Test
    fun `eliminar pide confirmacion y se puede cancelar`() {
        // Arrange
        coEvery { eventos.eliminar(1) } returns Result.success(Unit)
        montar(Rutas.EVENTOS)

        // Act
        compose.onNodeWithContentDescription("Opciones de Feria Vocacional Santiago").performClick()
        compose.onNodeWithText("Eliminar").performClick()

        // Assert
        compose.onNodeWithText("¿Eliminar evento?").assertExists()

        // Act
        compose.onNodeWithText("Cancelar").performClick()

        // Assert
        compose.onNodeWithText("¿Eliminar evento?").assertDoesNotExist()
        coVerify(exactly = 0) { eventos.eliminar(any()) }
    }

    @Test
    fun `confirmar la eliminacion borra el evento de la lista`() {
        // Arrange
        coEvery { eventos.eliminar(1) } returns Result.success(Unit)
        montar(Rutas.EVENTOS)

        // Act
        compose.onNodeWithContentDescription("Opciones de Feria Vocacional Santiago").performClick()
        compose.onNodeWithText("Eliminar").performClick()
        compose.onAllNodesWithText("Eliminar").onLast().performClick()   // botón del diálogo

        // Assert
        esperarTexto("EVENTO ELIMINADO")
        compose.onNodeWithText("Feria Vocacional Santiago").assertDoesNotExist()
    }

    @Test
    fun `Editar abre el formulario con el id del evento`() {
        // Arrange
        montar(Rutas.EVENTOS)

        // Act
        compose.onNodeWithContentDescription("Opciones de Feria Vocacional Santiago").performClick()
        compose.onNodeWithText("Editar").performClick()

        // Assert
        assertEquals(Rutas.EVENTO_FORMULARIO, rutaActual)
        assertEquals(1L, nav.currentBackStackEntry?.arguments?.getLong("id"))
        compose.onNodeWithText("Editar evento").assertExists()
    }

    @Test
    fun `sin eventos se muestra el estado vacio`() {
        // Arrange
        coEvery { eventos.listar() } returns Result.success(emptyList())

        // Act
        montar(Rutas.EVENTOS)

        // Assert
        compose.onNodeWithText("Aún no hay eventos. Crea el primero con \"Nuevo evento\".").assertExists()
    }

    @Test
    fun `mientras carga se ve el indicador de progreso`() {
        // Arrange
        coEvery { eventos.listar() } coAnswers { CompletableDeferred<Result<List<EventoDto>>>().await() }

        // Act
        montar(Rutas.EVENTOS)

        // Assert
        compose.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
    }

    @Test
    fun `con el servidor caido se muestra el error y Reintentar vuelve a cargar`() {
        // Arrange
        coEvery { eventos.listar() } returns Result.failure(IllegalStateException("NO SE PUDO CONECTAR CON EL SERVIDOR")) andThen
            Result.success(listOf(feria))
        montar(Rutas.EVENTOS)
        compose.onNodeWithText("NO SE PUDO CONECTAR CON EL SERVIDOR").assertExists()

        // Act
        compose.onNodeWithText("Reintentar").performClick()

        // Assert
        compose.onNodeWithText("Feria Vocacional Santiago").assertExists()
    }

    @Test
    fun `los botones de la lista llevan al formulario nuevo y a feriados`() {
        // Arrange
        montar(Rutas.EVENTOS)

        // Act
        compose.onNodeWithContentDescription("Ver feriados").performClick()

        // Assert
        assertEquals(Rutas.FERIADOS, rutaActual)

        // Act
        compose.onNodeWithContentDescription("Volver").performClick()
        compose.onNodeWithText("Nuevo evento", useUnmergedTree = true).performClick()

        // Assert
        assertEquals(Rutas.EVENTO_FORMULARIO, rutaActual)
        compose.onNodeWithText("Nuevo evento").assertExists()
    }

    // ---------- Formulario de evento ----------

    @Test
    fun `guardar el formulario vacio muestra los errores`() {
        // Arrange
        montar(Rutas.eventoFormulario())

        // Act
        compose.onNodeWithText("Guardar").performClick()

        // Assert
        compose.onNodeWithText("DEBE SELECCIONAR FECHA").assertExists()
        compose.onNodeWithText("DEBE SELECCIONAR UN TIPO").assertExists()
    }

    @Test
    fun `crear un evento completo vuelve a la lista con mensaje`() {
        // Arrange
        val enviado = slot<EventoDto>()
        coEvery { eventos.crear(capture(enviado)) } returns Result.success(DatosDePrueba.evento(id = 4))
        montar(Rutas.EVENTOS)
        // El texto del botón flotante no queda fusionado con el botón, por eso se busca sin fusionar
        compose.onNodeWithText("Nuevo evento", useUnmergedTree = true).performClick()

        // Act
        campo("Nombre (ej: Feria Vocacional 2026)").performTextInput("Feria Duoc Puente Alto")
        campo("Establecimiento o lugar").performTextInput("Mall Plaza Tobalaba")
        campo("Comuna").performTextInput("Puente Alto")
        compose.onNodeWithText("Fecha").performClick()
        (ShadowDialog.getLatestDialog() as DatePickerDialog).apply {
            updateDate(2026, 11, 15)
            getButton(DatePickerDialog.BUTTON_POSITIVE).performClick()
        }
        compose.onNodeWithText("Colegio").performClick()
        compose.onNodeWithText("En curso").performScrollTo().performClick()
        compose.onNodeWithText("Guardar").performClick()

        // Assert
        esperarTexto("EVENTO CREADO")
        assertEquals(Rutas.EVENTOS, rutaActual)
        with(enviado.captured) {
            assertEquals("2026-12-15", fecha)
            assertEquals(TipoEvento.COLEGIO, tipo)
            assertEquals(EstadoEvento.EN_CURSO, estado)
        }
    }

    @Test
    fun `una fecha feriado muestra el aviso en el formulario`() {
        // Arrange
        montar(Rutas.eventoFormulario())

        // Act
        compose.onNodeWithText("Fecha").performClick()
        (ShadowDialog.getLatestDialog() as DatePickerDialog).apply {
            updateDate(2026, 11, 8)
            getButton(DatePickerDialog.BUTTON_POSITIVE).performClick()
        }

        // Assert
        compose.onNodeWithText("Es feriado: Inmaculada Concepción").assertExists()
    }

    @Test
    fun `editar carga los datos del evento y guarda los cambios`() {
        // Arrange
        coEvery { eventos.actualizar(1, any()) } returns Result.success(feria)
        montar(Rutas.EVENTOS)
        compose.runOnIdle { nav.navigate(Rutas.eventoFormulario(1)) }   // se abre desde la lista, como en la app

        // Assert
        compose.onNodeWithText("Feria Vocacional Santiago").assertExists()
        compose.onNodeWithText("15/10/2026").assertExists()

        // Act
        compose.onNodeWithText("Guardar").performClick()

        // Assert
        esperarTexto("EVENTO ACTUALIZADO")
        coVerify { eventos.actualizar(1, any()) }
    }

    @Test
    fun `si el servidor rechaza el guardado se queda en el formulario`() {
        // Arrange
        coEvery { eventos.actualizar(1, any()) } returns Result.failure(IllegalStateException("ERROR EN EL SERVIDOR"))
        montar(Rutas.eventoFormulario(1))

        // Act
        compose.onNodeWithText("Guardar").performClick()

        // Assert
        esperarTexto("ERROR EN EL SERVIDOR")
        assertEquals(Rutas.EVENTO_FORMULARIO, rutaActual)
    }

    @Test
    fun `mientras guarda el boton muestra Guardando`() {
        // Arrange
        coEvery { eventos.actualizar(1, any()) } coAnswers { CompletableDeferred<Result<EventoDto>>().await() }
        montar(Rutas.eventoFormulario(1))

        // Act
        compose.onNodeWithText("Guardar").performClick()

        // Assert
        compose.onNodeWithText("Guardando...").assertExists()
    }

    @Test
    fun `si el evento a editar no carga se puede reintentar`() {
        // Arrange
        coEvery { eventos.obtener(1) } returns Result.failure(IllegalStateException("EL REGISTRO NO EXISTE")) andThen
            Result.success(feria)
        montar(Rutas.eventoFormulario(1))
        compose.onNodeWithText("EL REGISTRO NO EXISTE").assertExists()

        // Act
        compose.onNodeWithText("Reintentar").performClick()

        // Assert
        compose.onNodeWithText("Feria Vocacional Santiago").assertExists()
    }
}
