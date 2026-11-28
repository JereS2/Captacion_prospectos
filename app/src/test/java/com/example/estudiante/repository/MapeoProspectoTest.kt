package com.example.estudiante.repository

import com.example.estudiante.util.DatosDePrueba
import com.example.estudiante.viewmodel.EstudianteUIState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class MapeoProspectoTest {

    private val informatica = "Escuela de Informática y Telecomunicaciones|Ingeniería en Informática"
    private val marketingOnline = "Duoc Online|Ingeniería en Marketing Digital"

    @Test
    fun `separarApellidos divide en paterno y materno`() {
        // Act + Assert
        assertEquals("Pérez" to "Soto", separarApellidos("Pérez Soto"))
        assertEquals("Silva" to null, separarApellidos("  Silva "))
        assertEquals("De" to "la Fuente Rojas", separarApellidos("De la Fuente Rojas"))
    }

    @Test
    fun `cupon del kiosco se convierte al formato del servidor`() {
        // Arrange
        val estudiante = DatosDePrueba.estudiante(carreras = listOf(informatica, marketingOnline))

        // Act
        val dto = estudiante.aDto()

        // Assert
        assertEquals(estudiante.id, dto.id)
        assertEquals("Rojas", dto.apellidoPaterno)
        assertEquals("Fuentes", dto.apellidoMaterno)
        assertEquals("2008-03-14", dto.fechaNacimiento)
        assertEquals(Instant.ofEpochMilli(estudiante.fechaCaptura).toString(), dto.fechaCaptura)
        // Al servidor va el nombre visible; las carreras online llevan "(Online)" para distinguirlas
        assertEquals(listOf("Ingeniería en Informática", "Ingeniería en Marketing Digital (Online)"), dto.carreras)
        assertNull(dto.otraActividad)   // vacía en el teléfono -> no se envía
    }

    @Test
    fun `carrera que no esta en el catalogo se envia por su nombre`() {
        // Act + Assert
        assertEquals("Carrera Nueva", carreraANombre("Escuela X|Carrera Nueva"))
        assertEquals("Carrera Sin Escuela", carreraANombre("Carrera Sin Escuela"))
    }

    @Test
    fun `prospecto del servidor se carga en el formulario para editarlo`() {
        // Arrange
        val dto = DatosDePrueba.prospecto(carreras = listOf("Ingeniería en Marketing Digital (Online)", "Carrera Antigua"))

        // Act
        val formulario = dto.aFormulario()

        // Assert
        assertEquals("Rojas Fuentes", formulario.apellidos)
        assertEquals(LocalDate.of(2008, 3, 14), formulario.fechaNacimiento!!.aFechaLocal())
        assertEquals(setOf("Alameda"), formulario.sedes)
        // Las conocidas vuelven a su id del catálogo; las desconocidas se conservan tal cual
        assertEquals(listOf(marketingOnline, "Carrera Antigua"), formulario.carreras)
        assertEquals("", formulario.otraActividad)
        assertEquals(true, formulario.autorizo)
    }

    @Test
    fun `al guardar la edicion se conservan id, evento y fecha de captura originales`() {
        // Arrange
        val original = DatosDePrueba.prospecto(eventoId = 9L)
        val editado = original.aFormulario().copy(nombre = "Camila Andrea", comuna = "Providencia")

        // Act
        val dto = editado.aDto(original)

        // Assert
        assertEquals(original.id, dto.id)
        assertEquals(9L, dto.eventoId)
        assertEquals(original.fechaCaptura, dto.fechaCaptura)
        assertEquals("Camila Andrea", dto.nombre)
        assertEquals("Providencia", dto.comuna)
    }

    @Test
    fun `formulario completo se convierte en entidad Room con su evento`() {
        // Arrange
        val formulario = DatosDePrueba.prospecto().aFormulario()

        // Act
        val estudiante = formulario.aEstudiante(eventoId = 4L)

        // Assert
        assertEquals(4L, estudiante.eventoId)
        assertEquals(formulario.rut, estudiante.rut)
        assertEquals(listOf("Alameda"), estudiante.sedes)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `formulario sin fecha de nacimiento no se puede convertir`() {
        // Arrange
        val incompleto = EstudianteUIState(afirmacion = 1)

        // Act
        incompleto.aEstudiante(null)
    }

    @Test
    fun `conversion de fechas ida y vuelta no cambia el dia`() {
        // Arrange
        val fecha = LocalDate.of(2007, 12, 31)

        // Act
        val vuelta = fechaAMilis(fecha.toString()).aFechaLocal()

        // Assert
        assertEquals(fecha, vuelta)
        assertEquals("2007-12-31", milisAFecha(fecha.aMilis()))
    }
}
