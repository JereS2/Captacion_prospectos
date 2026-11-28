package com.example.estudiante.view.admin

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.example.estudiante.Rutas
import com.example.estudiante.data.external.Feriado
import com.example.estudiante.model.CatalogoAfirmaciones
import com.example.estudiante.remote.ApiException
import com.example.estudiante.remote.dto.ProspectoDto
import com.example.estudiante.repository.EventoActivo
import com.example.estudiante.util.DatosDePrueba
import com.example.estudiante.util.PruebaPantallaAdmin
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.slot
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PantallasAdminProspectosTest : PruebaPantallaAdmin() {

    // ---------- Lista de prospectos ----------

    @Test
    fun `la lista muestra cada prospecto con su primera opcion`() {
        // Act
        montar(Rutas.PROSPECTOS)

        // Assert
        compose.onNodeWithText("Todos los eventos").assertExists()
        compose.onNodeWithText("2 prospectos").assertExists()
        compose.onNodeWithText("Camila Rojas Fuentes", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("1ª opción: Ingeniería en Informática", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `tocar un prospecto abre su detalle`() {
        // Arrange
        montar(Rutas.PROSPECTOS)

        // Act
        compose.onNodeWithText("Camila Rojas Fuentes", useUnmergedTree = true).performClick()

        // Assert
        assertEquals(Rutas.PROSPECTO_DETALLE, rutaActual)
        assertEquals(DatosDePrueba.ID, nav.currentBackStackEntry?.arguments?.getString("id"))
    }

    @Test
    fun `elegir un evento en el filtro muestra solo sus prospectos`() {
        // Arrange
        coEvery { prospectos.listarRemotos(2) } returns Result.success(listOf(matias))
        montar(Rutas.PROSPECTOS)

        // Act
        compose.onNodeWithText("Todos los eventos").performClick()
        compose.onNodeWithText("Charla Liceo Maipú").performClick()

        // Assert
        compose.onNodeWithText("1 prospecto").assertExists()
        compose.onNodeWithText("Matías Rojas Fuentes", useUnmergedTree = true).assertExists()
        coVerify { prospectos.listarRemotos(2) }
    }

    @Test
    fun `evento sin prospectos y servidor vacio tienen su propio mensaje`() {
        // Arrange
        coEvery { prospectos.listarRemotos(any()) } returns Result.success(emptyList())
        eventoActivo.seleccionar(EventoActivo(1, "Feria Vocacional Santiago"))
        montar(Rutas.PROSPECTOS)

        // Assert
        compose.onNodeWithText("No hay prospectos en este evento.").assertExists()

        // Act
        compose.onNodeWithText("Feria Vocacional Santiago").performClick()
        compose.onAllNodesWithText("Todos los eventos").onLast().performClick()

        // Assert
        compose.onNodeWithText("El servidor aún no tiene prospectos.").assertExists()
    }

    @Test
    fun `un evento activo que no viene en la lista se muestra por su numero`() {
        // Arrange
        eventoActivo.seleccionar(EventoActivo(9, "Evento antiguo"))

        // Act
        montar(Rutas.PROSPECTOS)

        // Assert
        compose.onNodeWithText("Evento #9").assertExists()
    }

    @Test
    fun `deslizar hacia abajo vuelve a pedir la lista`() {
        // Arrange
        montar(Rutas.PROSPECTOS)

        // Act
        compose.onNode(hasScrollAction()).performTouchInput { swipeDown() }
        compose.waitForIdle()

        // Assert
        coVerify(exactly = 2) { prospectos.listarRemotos(null) }
    }

    @Test
    fun `con el servidor caido la lista muestra el error`() {
        // Arrange
        coEvery { prospectos.listarRemotos(any()) } returns Result.failure(IllegalStateException("NO SE PUDO CONECTAR CON EL SERVIDOR"))

        // Act
        montar(Rutas.PROSPECTOS)

        // Assert
        compose.onNodeWithText("NO SE PUDO CONECTAR CON EL SERVIDOR").assertExists()
        compose.onNodeWithText("Reintentar").assertExists()
    }

    // ---------- Detalle ----------

    @Test
    fun `el detalle muestra todos los datos del cupon`() {
        // Act
        montar(Rutas.prospectoDetalle(DatosDePrueba.ID))

        // Assert
        compose.onNodeWithText("20456789-1").assertExists()
        compose.onNodeWithText("14/03/2008").assertExists()
        compose.onNodeWithText("camila@gmail.com").assertExists()
        compose.onNodeWithText("Instituto Nacional (Santiago)").assertExists()
        compose.onNodeWithText("Diurna").performScrollTo().assertExists()
        compose.onNodeWithText("Analista Programador").performScrollTo().assertExists()
        compose.onNodeWithText(CatalogoAfirmaciones.textos[1]).performScrollTo().assertExists()
        compose.onNodeWithText("Evento #1").performScrollTo().assertExists()
    }

    @Test
    fun `detalle de un cupon sin evento y con otra actividad`() {
        // Arrange
        val otro: ProspectoDto = camila.copy(
            eventoId = null, actividadActual = "Otra", otraActividad = "Trabajo en retail", afirmacion = 9,
            fechaCaptura = null, updatedAt = null
        )
        coEvery { prospectos.obtenerRemoto(any()) } returns Result.success(otro)

        // Act
        montar(Rutas.prospectoDetalle(DatosDePrueba.ID))

        // Assert
        compose.onNodeWithText("Otra: Trabajo en retail").assertExists()
        compose.onNodeWithText("Afirmación 9").performScrollTo().assertExists()
        compose.onNodeWithText("Sin evento").performScrollTo().assertExists()
    }

    @Test
    fun `eliminar desde el detalle pide confirmacion y vuelve a la lista con mensaje`() {
        // Arrange
        coEvery { prospectos.eliminarRemoto(DatosDePrueba.ID) } returns Result.success(Unit)
        montar(Rutas.PROSPECTOS)
        compose.runOnIdle { nav.navigate(Rutas.prospectoDetalle(DatosDePrueba.ID)) }

        // Act: primero se cancela, luego se confirma
        compose.onNodeWithContentDescription("Eliminar").performClick()
        compose.onNodeWithText("¿Eliminar prospecto?").assertExists()
        compose.onNodeWithText("Cancelar").performClick()
        compose.onNodeWithContentDescription("Eliminar").performClick()
        compose.onNodeWithText("Eliminar").performClick()

        // Assert
        esperarTexto("PROSPECTO ELIMINADO")
        assertEquals(Rutas.PROSPECTOS, rutaActual)
        coVerify(exactly = 1) { prospectos.eliminarRemoto(DatosDePrueba.ID) }
    }

    @Test
    fun `si el detalle no carga se puede reintentar y el lapiz abre la edicion`() {
        // Arrange
        coEvery { prospectos.obtenerRemoto(any()) } returns Result.failure(IllegalStateException("EL REGISTRO NO EXISTE")) andThen
            Result.success(camila)
        montar(Rutas.prospectoDetalle(DatosDePrueba.ID))

        // Act
        compose.onNodeWithText("Reintentar").performClick()
        compose.onNodeWithContentDescription("Editar").performClick()

        // Assert
        assertEquals(Rutas.PROSPECTO_EDITAR, rutaActual)
    }

    // ---------- Edición ----------

    @Test
    fun `la edicion muestra los mismos campos del kiosco con los datos cargados`() {
        // Act
        montar(Rutas.prospectoEditar(DatosDePrueba.ID))

        // Assert
        compose.onNodeWithText("20456789-1").assertExists()
        compose.onNodeWithText("Rojas Fuentes").assertExists()
        compose.onNodeWithText("Carreras (2/3)").performScrollTo().assertExists()
        compose.onNodeWithText("Guardar cambios").assertExists()
    }

    // Nota: el diálogo "Agregar carrera" (buscador + lista) se verificó a mano en el emulador.
    // En Robolectric la ventana del diálogo con una lista perezosa nunca termina de medirse
    // (Compose no queda inactivo), así que esa parte no tiene prueba automática.

    @Test
    fun `las flechas cambian la prioridad y la X quita la carrera`() {
        // Arrange
        montar(Rutas.prospectoEditar(DatosDePrueba.ID))
        val bajar = compose.onAllNodesWithContentDescription("Bajar prioridad")
        val quitar = compose.onAllNodesWithContentDescription("Quitar carrera")

        // Act: en este formulario tan largo Robolectric no acierta el toque simulado sobre los
        // íconos, por eso se ejecuta directamente la acción de clic del botón (mismo efecto)
        bajar[0].performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        quitar[1].performSemanticsAction(SemanticsActions.OnClick)

        // Assert: Informática bajó al segundo lugar y luego se quitó
        compose.onNodeWithText("Carreras (1/3)").assertExists()
        compose.onNodeWithText("Analista Programador").assertExists()
        compose.onNodeWithText("Ingeniería en Informática").assertDoesNotExist()
    }

    @Test
    fun `con tres carreras ya no se ofrece agregar otra`() {
        // Arrange
        coEvery { prospectos.obtenerRemoto(any()) } returns Result.success(
            camila.copy(carreras = listOf("Auditoría", "Publicidad", "Analista Programador"))
        )

        // Act
        montar(Rutas.prospectoEditar(DatosDePrueba.ID))

        // Assert
        compose.onNodeWithText("Carreras (3/3)").performScrollTo().assertExists()
        compose.onNodeWithText("Agregar carrera").assertDoesNotExist()
    }

    @Test
    fun `guardar cambios validos vuelve al detalle con mensaje`() {
        // Arrange
        val enviado = slot<ProspectoDto>()
        coEvery { prospectos.actualizarRemoto(DatosDePrueba.ID, capture(enviado)) } returns Result.success(camila)
        montar(Rutas.prospectoDetalle(DatosDePrueba.ID))
        compose.onNodeWithContentDescription("Editar").performClick()

        // Act
        campo("Comuna donde vives").performTextClearance()
        campo("Comuna donde vives").performTextInput("Providencia")
        compose.onNodeWithText("Guardar cambios").performClick()

        // Assert
        esperarTexto("CAMBIOS GUARDADOS")
        assertEquals(Rutas.PROSPECTO_DETALLE, rutaActual)
        assertEquals("Providencia", enviado.captured.comuna)
    }

    @Test
    fun `datos invalidos marcan los campos y no se envian`() {
        // Arrange
        montar(Rutas.prospectoEditar(DatosDePrueba.ID))

        // Act
        campo("Nombre").performTextClearance()
        compose.onNodeWithText("Guardar cambios").performClick()

        // Assert
        esperarTexto("REVISA LOS CAMPOS MARCADOS EN ROJO")
        compose.onNodeWithText("NO PUEDE ESTAR VACÍO").assertExists()
        coVerify(exactly = 0) { prospectos.actualizarRemoto(any(), any()) }
    }

    @Test
    fun `RUT ya registrado muestra el mensaje y no cierra`() {
        // Arrange
        coEvery { prospectos.actualizarRemoto(any(), any()) } returns
            Result.failure(ApiException("ESTE RUT YA ESTÁ REGISTRADO", 409))
        montar(Rutas.prospectoEditar(DatosDePrueba.ID))

        // Act
        compose.onNodeWithText("Guardar cambios").performClick()

        // Assert
        esperarTexto("ESTE RUT YA ESTÁ REGISTRADO")
        assertEquals(Rutas.PROSPECTO_EDITAR, rutaActual)
    }

    @Test
    fun `si la edicion no carga se muestra el error`() {
        // Arrange
        coEvery { prospectos.obtenerRemoto(any()) } returns Result.failure(IllegalStateException("SIN CONEXIÓN"))

        // Act
        montar(Rutas.prospectoEditar(DatosDePrueba.ID))

        // Assert
        compose.onNodeWithText("SIN CONEXIÓN").assertExists()
    }

    // ---------- Reporte ----------

    @Test
    fun `el reporte muestra el ranking con totales y primeras opciones`() {
        // Act
        montar(Rutas.REPORTE)

        // Assert
        compose.onNodeWithText("1. Ingeniería en Informática").assertExists()
        compose.onNodeWithText("2 la eligieron como primera opción").assertExists()
        compose.onNodeWithText("2. Publicidad").assertExists()
        compose.onNodeWithText("1 la eligió como primera opción").assertExists()
    }

    @Test
    fun `el reporte vacio y con error tienen su mensaje`() {
        // Arrange
        coEvery { prospectos.reporteCarreras(null) } returns Result.success(emptyList())
        coEvery { prospectos.reporteCarreras(1) } returns Result.failure(IllegalStateException("SIN CONEXIÓN"))
        montar(Rutas.REPORTE)

        // Assert
        compose.onNodeWithText("Todavía no hay cupones para calcular el reporte.").assertExists()

        // Act
        compose.onNodeWithText("Todos los eventos").performClick()
        compose.onNodeWithText("Feria Vocacional Santiago").performClick()

        // Assert
        compose.onNodeWithText("SIN CONEXIÓN").assertExists()
    }

    // ---------- Feriados (API externa) ----------

    private val anioNuevo = Feriado(LocalDate.of(2026, 1, 1), "Año Nuevo", true)
    private val morroDeArica = Feriado(LocalDate.of(2026, 6, 7), "Asalto y Toma del Morro de Arica", false)

    @Test
    fun `feriados marca pasados y proximos y destaca el siguiente`() {
        // Arrange
        coEvery { feriados.feriados(2026, false) } returns Result.success(listOf(anioNuevo, morroDeArica, inmaculada))

        // Act
        montar(Rutas.FERIADOS)

        // Assert
        compose.onNodeWithText("Feriados 2026").assertExists()
        compose.onNodeWithText("Próximo feriado: en 10 días").assertExists()
        compose.onNodeWithText("Feriado regional", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("Pasado").fetchSemanticsNodes().size.let { assertEquals(2, it) }
        compose.onNodeWithText("Próximo").assertExists()
    }

    @Test
    fun `el resumen dice manana cuando falta un dia`() {
        // Arrange
        hoy = LocalDate.of(2026, 12, 7)

        // Act
        montar(Rutas.FERIADOS)

        // Assert
        compose.onNodeWithText("Próximo feriado: mañana").assertExists()
    }

    @Test
    fun `el dia del feriado se marca como Hoy`() {
        // Arrange
        hoy = inmaculada.fecha

        // Act
        montar(Rutas.FERIADOS)

        // Assert
        compose.onNodeWithText("Hoy es feriado").assertExists()
        compose.onNodeWithText("Hoy").assertExists()
    }

    @Test
    fun `a fin de anio ya no quedan feriados`() {
        // Arrange
        hoy = LocalDate.of(2026, 12, 31)

        // Act
        montar(Rutas.FERIADOS)

        // Assert
        compose.onNodeWithText("Ya pasaron todos los feriados de 2026").assertExists()
    }

    @Test
    fun `sin internet se puede reintentar la consulta a la API`() {
        // Arrange
        coEvery { feriados.feriados(2026, any()) } returns
            Result.failure(IllegalStateException("NO SE PUDO CONECTAR CON EL SERVICIO DE FERIADOS")) andThen
            Result.success(emptyList())
        montar(Rutas.FERIADOS)
        compose.onNodeWithText("NO SE PUDO CONECTAR CON EL SERVICIO DE FERIADOS").assertExists()

        // Act
        compose.onNodeWithText("Reintentar").performClick()

        // Assert
        compose.onNodeWithText("No hay feriados informados para 2026.").assertExists()
        coVerify { feriados.feriados(2026, true) }
    }
}
