package com.example.estudiante.viewmodel

import android.database.sqlite.SQLiteException
import com.example.estudiante.model.CatalogoCarreras
import com.example.estudiante.model.Estudiante
import com.example.estudiante.repository.EventoActivo
import com.example.estudiante.repository.ProspectoRepository
import com.example.estudiante.repository.ResultadoSincronizacion
import com.example.estudiante.util.EventoActivoFalso
import com.example.estudiante.util.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.Calendar

class EstudianteViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: ProspectoRepository
    private lateinit var eventoActivo: EventoActivoFalso
    private lateinit var viewModel: EstudianteViewModel

    @Before
    fun setUp() {
        repository = mockk()
        coEvery { repository.insertar(any()) } returns Unit
        coEvery { repository.sincronizar(any()) } returns Result.success(ResultadoSincronizacion(1, 1, emptyList()))
        eventoActivo = EventoActivoFalso()
        viewModel = EstudianteViewModel(repository, eventoActivo)
    }

    // ---------- Ayudas ----------

    private val estado get() = viewModel.estado.value

    /** Fecha de nacimiento a partir de hoy: [anios] años atrás, corrida [dias] días. */
    private fun nacimiento(anios: Int, dias: Int = 0): Long =
        Calendar.getInstance().apply {
            add(Calendar.YEAR, -anios)
            add(Calendar.DAY_OF_MONTH, dias)
        }.timeInMillis

    /** Deja los datos personales correctos, para probar un campo a la vez. */
    private fun llenarDatosPersonalesValidos() = with(viewModel) {
        onRutChange("12345678-5")
        onNombreChange("Camila")
        onApellidosChange("Rojas Fuentes")
        onFechaNacimientoChange(nacimiento(18))
        onGeneroChange("Femenino")
        onComunaChange("Santiago")
        onCelularChange("912345678")
        onEmailChange("camila@gmail.com")
    }

    private fun llenarActividadValida() = with(viewModel) {
        onActividadActualChange("4° Medio")
        onEstablecimientoChange("Liceo A-123")
        onComunaEstablecimientoChange("Maipú")
        onJornadaChange("Diurna - La V: 08.30 a 19.00 hrs")
    }

    private fun llenarFormularioCompleto() {
        viewModel.onAutorizoChange(true)
        llenarDatosPersonalesValidos()
        llenarActividadValida()
        viewModel.onSedeChange("Alameda")
        viewModel.onCarreraToggle(CatalogoCarreras.todas.first().id)
        viewModel.onNivelInteresChange("Alto")
        viewModel.onAfirmacionChange(2)
    }

    // ---------- RUT (módulo 11) ----------

    @Test
    fun `rut con digito verificador correcto es valido`() {
        // Arrange
        llenarDatosPersonalesValidos()
        viewModel.onRutChange("12345678-5")

        // Act
        val valido = viewModel.validarDatosPersonales()

        // Assert
        assertTrue(valido)
        assertNull(estado.errores.rut)
    }

    @Test
    fun `rut con digito verificador K es valido`() {
        // Arrange: 10000013 da resto 10, que corresponde a K
        llenarDatosPersonalesValidos()
        viewModel.onRutChange("10000013-K")

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        assertNull(estado.errores.rut)
    }

    @Test
    fun `rut con digito verificador 0 es valido`() {
        // Arrange: 10000004 da resto 11, que corresponde a 0
        llenarDatosPersonalesValidos()
        viewModel.onRutChange("10000004-0")

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        assertNull(estado.errores.rut)
    }

    @Test
    fun `rut con digito verificador incorrecto muestra RUT INVALIDO`() {
        // Arrange
        llenarDatosPersonalesValidos()
        viewModel.onRutChange("12345678-9")

        // Act
        val valido = viewModel.validarDatosPersonales()

        // Assert
        assertFalse(valido)
        assertEquals("RUT INVÁLIDO", estado.errores.rut)
    }

    @Test
    fun `rut escrito sin guion se acepta y queda guardado con guion`() {
        // Arrange
        viewModel.onRutChange("123456785")

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        val estado = viewModel.estado.value
        assertEquals("12345678-5", estado.rut)
        assertNull(estado.errores.rut)
    }

    @Test
    fun `rut sin guion con digito verificador incorrecto muestra RUT INVALIDO`() {
        // Arrange
        viewModel.onRutChange("123456789")

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        assertEquals("RUT INVÁLIDO", viewModel.estado.value.errores.rut)
    }

    @Test
    fun `rut con guion pero sin digito verificador muestra el formato esperado`() {
        // Arrange
        viewModel.onRutChange("12345678-")

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        val estado = viewModel.estado.value
        assertEquals("12345678-", estado.rut)
        assertEquals("FORMATO: 12345678-9", estado.errores.rut)
    }

    @Test
    fun `rut sin guion o muy corto muestra el formato esperado`() {
        // Arrange
        llenarDatosPersonalesValidos()
        viewModel.onRutChange("123456")

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        assertEquals("FORMATO: 12345678-9", estado.errores.rut)
    }

    @Test
    fun `rut vacio muestra que no puede estar vacio`() {
        // Arrange
        llenarDatosPersonalesValidos()
        viewModel.onRutChange("")

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        assertEquals("NO PUEDE ESTAR VACÍO", estado.errores.rut)
    }

    // ---------- Filtros mientras se escribe ----------

    @Test
    fun `onRutChange deja solo numeros, guion y K en mayuscula`() {
        // Act
        viewModel.onRutChange("1.000.001 3-k")

        // Assert
        assertEquals("10000013-K", estado.rut)
    }

    @Test
    fun `onRutChange ignora un segundo guion o mas de 9 digitos`() {
        // Arrange
        viewModel.onRutChange("12345678-5")

        // Act
        viewModel.onRutChange("12345678-5-")
        viewModel.onRutChange("123456789-01")

        // Assert: se conserva el último valor aceptado
        assertEquals("12345678-5", estado.rut)
    }

    @Test
    fun `nombre y apellidos aceptan solo letras y espacios con tildes y enie`() {
        // Act
        viewModel.onNombreChange("José 2")
        viewModel.onApellidosChange("Muñoz_Pérez!")

        // Assert
        assertEquals("José ", estado.nombre)
        assertEquals("MuñozPérez", estado.apellidos)
    }

    @Test
    fun `nombre se corta en 50 caracteres`() {
        // Act
        viewModel.onNombreChange("a".repeat(70))

        // Assert
        assertEquals(50, estado.nombre.length)
    }

    @Test
    fun `celular deja solo 9 digitos`() {
        // Act
        viewModel.onCelularChange("+56 9 1234-5678")

        // Assert: el 56 del código de país también son dígitos, así que se toman los 9 primeros
        assertEquals("569123456", estado.celular)
    }

    @Test
    fun `email quita los espacios`() {
        // Act
        viewModel.onEmailChange(" camila @gmail.com ")

        // Assert
        assertEquals("camila@gmail.com", estado.email)
    }

    @Test
    fun `comunas solo aceptan letras y se cortan en 40 caracteres`() {
        // Act
        viewModel.onComunaChange("Ñuñoa 123")
        viewModel.onComunaEstablecimientoChange("x".repeat(45))

        // Assert
        assertEquals("Ñuñoa ", estado.comuna)
        assertEquals(40, estado.comunaEstablecimiento.length)
    }

    @Test
    fun `cambiar un campo borra su mensaje de error`() {
        // Arrange: se valida vacío para que aparezcan los errores
        viewModel.validarDatosPersonales()
        assertEquals("NO PUEDE ESTAR VACÍO", estado.errores.nombre)

        // Act
        viewModel.onNombreChange("Camila")

        // Assert
        assertNull(estado.errores.nombre)
    }

    // ---------- Edad (calcularEdad) ----------

    @Test
    fun `fecha de nacimiento vacia pide seleccionar fecha`() {
        // Arrange
        llenarDatosPersonalesValidos()
        viewModel.onFechaNacimientoChange(null)

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        assertEquals("DEBE SELECCIONAR FECHA", estado.errores.fechaNacimiento)
    }

    @Test
    fun `fecha de nacimiento futura no es valida`() {
        // Arrange
        llenarDatosPersonalesValidos()
        viewModel.onFechaNacimientoChange(nacimiento(anios = 0, dias = 2))

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        assertEquals("FECHA NO PUEDE SER FUTURA", estado.errores.fechaNacimiento)
    }

    @Test
    fun `quien cumple 17 hoy ya puede inscribirse`() {
        // Arrange
        llenarDatosPersonalesValidos()
        viewModel.onFechaNacimientoChange(nacimiento(17))

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        assertNull(estado.errores.fechaNacimiento)
    }

    @Test
    fun `quien cumple 17 manana todavia tiene 16`() {
        // Arrange: el cumpleaños es mañana, así que aún no se suma el año
        llenarDatosPersonalesValidos()
        viewModel.onFechaNacimientoChange(nacimiento(anios = 17, dias = 1))

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        assertEquals("DEBES TENER AL MENOS 17 AÑOS", estado.errores.fechaNacimiento)
    }

    @Test
    fun `quien cumple 17 el proximo mes todavia tiene 16`() {
        // Arrange: el mes de nacimiento aún no llega
        llenarDatosPersonalesValidos()
        viewModel.onFechaNacimientoChange(
            Calendar.getInstance().apply { add(Calendar.YEAR, -17); add(Calendar.MONTH, 1) }.timeInMillis
        )

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        assertEquals("DEBES TENER AL MENOS 17 AÑOS", estado.errores.fechaNacimiento)
    }

    @Test
    fun `quien cumplio 17 ayer es valido`() {
        // Arrange
        llenarDatosPersonalesValidos()
        viewModel.onFechaNacimientoChange(nacimiento(anios = 17, dias = -1))

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        assertNull(estado.errores.fechaNacimiento)
    }

    @Test
    fun `100 anios es el maximo permitido`() {
        // Arrange
        llenarDatosPersonalesValidos()
        viewModel.onFechaNacimientoChange(nacimiento(100))

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        assertNull(estado.errores.fechaNacimiento)
    }

    @Test
    fun `mas de 100 anios no es una fecha valida`() {
        // Arrange
        llenarDatosPersonalesValidos()
        viewModel.onFechaNacimientoChange(nacimiento(101))

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        assertEquals("FECHA NO VÁLIDA", estado.errores.fechaNacimiento)
    }

    // ---------- Resto de datos personales ----------

    @Test
    fun `nombre y apellidos de una sola letra son muy cortos`() {
        // Arrange
        llenarDatosPersonalesValidos()
        viewModel.onNombreChange("A")
        viewModel.onApellidosChange("B ")

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        assertEquals("DEBE TENER AL MENOS 2 LETRAS", estado.errores.nombre)
        assertEquals("DEBE TENER AL MENOS 2 LETRAS", estado.errores.apellidos)
    }

    @Test
    fun `celular que no empieza con 9 o no tiene 9 digitos es invalido`() {
        // Arrange
        llenarDatosPersonalesValidos()
        viewModel.onCelularChange("812345678")

        // Act
        val conOcho = viewModel.validarDatosPersonales()
        val errorConOcho = estado.errores.celular
        viewModel.onCelularChange("91234")
        viewModel.validarDatosPersonales()

        // Assert
        assertFalse(conOcho)
        assertEquals("DEBE TENER 9 DÍGITOS Y EMPEZAR CON 9", errorConOcho)
        assertEquals("DEBE TENER 9 DÍGITOS Y EMPEZAR CON 9", estado.errores.celular)
    }

    @Test
    fun `email sin arroba o sin dominio es invalido`() {
        // Arrange
        llenarDatosPersonalesValidos()

        // Act
        viewModel.onEmailChange("camila.gmail.com")
        viewModel.validarDatosPersonales()
        val sinArroba = estado.errores.email
        viewModel.onEmailChange("camila@gmail")
        viewModel.validarDatosPersonales()

        // Assert
        assertEquals("CORREO INVÁLIDO", sinArroba)
        assertEquals("CORREO INVÁLIDO", estado.errores.email)
    }

    @Test
    fun `genero sin elegir y comuna corta muestran sus errores`() {
        // Arrange
        llenarDatosPersonalesValidos()
        viewModel.onGeneroChange("")
        viewModel.onComunaChange("Al")

        // Act
        viewModel.validarDatosPersonales()

        // Assert
        assertEquals("DEBE SELECCIONAR GÉNERO", estado.errores.genero)
        assertEquals("COMUNA NO VÁLIDA", estado.errores.comuna)
    }

    @Test
    fun `formulario vacio marca todos los campos de datos personales`() {
        // Act
        val valido = viewModel.validarDatosPersonales()

        // Assert
        assertFalse(valido)
        with(estado.errores) {
            listOf(rut, nombre, apellidos, comuna, celular, email).forEach { assertEquals("NO PUEDE ESTAR VACÍO", it) }
        }
    }

    // ---------- Actividad actual ----------

    @Test
    fun `actividad valida permite continuar`() {
        // Arrange
        llenarActividadValida()

        // Act
        val valido = viewModel.validarActividadActual()

        // Assert
        assertTrue(valido)
    }

    @Test
    fun `sin actividad seleccionada pide elegir una opcion`() {
        // Arrange
        llenarActividadValida()
        viewModel.onActividadActualChange("")

        // Act
        viewModel.validarActividadActual()

        // Assert
        assertEquals("DEBE SELECCIONAR UNA OPCIÓN", estado.errores.actividadActual)
    }

    @Test
    fun `actividad Otra sin especificar pide escribirla`() {
        // Arrange
        llenarActividadValida()
        viewModel.onActividadActualChange("Otra")

        // Act
        val valido = viewModel.validarActividadActual()

        // Assert
        assertFalse(valido)
        assertEquals("DEBE ESPECIFICAR LA ACTIVIDAD", estado.errores.actividadActual)
    }

    @Test
    fun `actividad Otra con menos de 3 letras pide describirla mejor`() {
        // Arrange
        llenarActividadValida()
        viewModel.onActividadActualChange("Otra")
        viewModel.onOtraActividadChange("ab")

        // Act
        viewModel.validarActividadActual()

        // Assert
        assertEquals("DESCRIBE MEJOR TU ACTIVIDAD", estado.errores.actividadActual)
    }

    @Test
    fun `actividad Otra bien especificada es valida`() {
        // Arrange
        llenarActividadValida()
        viewModel.onActividadActualChange("Otra")
        viewModel.onOtraActividadChange("Trabajo en retail")

        // Act
        val valido = viewModel.validarActividadActual()

        // Assert
        assertTrue(valido)
    }

    @Test
    fun `otra actividad se corta en 60 caracteres`() {
        // Act
        viewModel.onOtraActividadChange("x".repeat(80))

        // Assert
        assertEquals(60, estado.otraActividad.length)
    }

    @Test
    fun `establecimiento solo con numeros debe contener letras`() {
        // Arrange
        llenarActividadValida()
        viewModel.onEstablecimientoChange("1234")

        // Act
        viewModel.validarActividadActual()

        // Assert
        assertEquals("DEBE CONTENER LETRAS", estado.errores.establecimiento)
    }

    @Test
    fun `establecimiento muy corto o vacio muestra su error`() {
        // Arrange
        llenarActividadValida()

        // Act
        viewModel.onEstablecimientoChange("A1")
        viewModel.validarActividadActual()
        val corto = estado.errores.establecimiento
        viewModel.onEstablecimientoChange("")
        viewModel.validarActividadActual()

        // Assert
        assertEquals("NOMBRE MUY CORTO", corto)
        assertEquals("NO PUEDE ESTAR VACÍO", estado.errores.establecimiento)
    }

    @Test
    fun `establecimiento con letras y numeros como Liceo A-123 es valido`() {
        // Arrange
        llenarActividadValida()
        viewModel.onEstablecimientoChange("Liceo A-123")

        // Act
        viewModel.validarActividadActual()

        // Assert
        assertNull(estado.errores.establecimiento)
    }

    @Test
    fun `comuna del establecimiento y jornada vacias muestran sus errores`() {
        // Arrange
        llenarActividadValida()
        viewModel.onComunaEstablecimientoChange("Lo")
        viewModel.onJornadaChange("")

        // Act
        viewModel.validarActividadActual()

        // Assert
        assertEquals("COMUNA NO VÁLIDA", estado.errores.comunaEstablecimiento)
        assertEquals("DEBE SELECCIONAR UNA JORNADA", estado.errores.jornada)
    }

    // ---------- Sedes y carreras ----------

    @Test
    fun `sin sedes no se puede continuar`() {
        // Act
        val valido = viewModel.validarSedes()

        // Assert
        assertFalse(valido)
        assertEquals("DEBE ELEGIR AL MENOS UNA SEDE", estado.errores.sedes)
    }

    @Test
    fun `tocar una sede dos veces la marca y la desmarca`() {
        // Act
        viewModel.onSedeChange("Alameda")
        val marcada = estado.sedes
        viewModel.onSedeChange("Alameda")

        // Assert
        assertEquals(setOf("Alameda"), marcada)
        assertTrue(estado.sedes.isEmpty())
    }

    @Test
    fun `con una sede elegida se puede continuar`() {
        // Arrange
        viewModel.onSedeChange("Maipú")

        // Act
        val valido = viewModel.validarSedes()

        // Assert
        assertTrue(valido)
        assertNull(estado.errores.sedes)
    }

    @Test
    fun `no se pueden elegir mas de 3 carreras`() {
        // Arrange
        val cuatro = CatalogoCarreras.todas.take(4).map { it.id }

        // Act
        cuatro.forEach(viewModel::onCarreraToggle)

        // Assert: la cuarta se ignora
        assertEquals(cuatro.take(3), estado.carreras)
    }

    @Test
    fun `quitar una carrera libera un cupo`() {
        // Arrange
        val ids = CatalogoCarreras.todas.take(4).map { it.id }
        ids.take(3).forEach(viewModel::onCarreraToggle)

        // Act
        viewModel.onCarreraToggle(ids[0])
        viewModel.onCarreraToggle(ids[3])

        // Assert
        assertEquals(listOf(ids[1], ids[2], ids[3]), estado.carreras)
    }

    @Test
    fun `mover una carrera cambia su prioridad`() {
        // Arrange
        val ids = CatalogoCarreras.todas.take(3).map { it.id }
        ids.forEach(viewModel::onCarreraToggle)

        // Act: la tercera sube un lugar
        viewModel.onCarreraMover(ids[2], -1)

        // Assert
        assertEquals(listOf(ids[0], ids[2], ids[1]), estado.carreras)
    }

    @Test
    fun `mover fuera de la lista o una carrera no elegida no cambia nada`() {
        // Arrange
        val ids = CatalogoCarreras.todas.take(2).map { it.id }
        ids.forEach(viewModel::onCarreraToggle)

        // Act
        viewModel.onCarreraMover(ids[0], -1)                      // ya es la primera
        viewModel.onCarreraMover(CatalogoCarreras.todas[5].id, 1)  // no está elegida

        // Assert
        assertEquals(ids, estado.carreras)
    }

    @Test
    fun `sin carreras no se puede continuar`() {
        // Act
        val valido = viewModel.validarCarreras()

        // Assert
        assertFalse(valido)
        assertEquals("DEBE ELEGIR AL MENOS UNA CARRERA", estado.errores.carreras)
    }

    @Test
    fun `con una carrera elegida se puede continuar`() {
        // Arrange
        viewModel.onCarreraToggle(CatalogoCarreras.todas.first().id)

        // Act
        val valido = viewModel.validarCarreras()

        // Assert
        assertTrue(valido)
    }

    // ---------- Nivel de interés ----------

    @Test
    fun `sin nivel ni afirmacion muestra ambos errores`() {
        // Act
        val valido = viewModel.validarInteres()

        // Assert
        assertFalse(valido)
        assertEquals("DEBE SELECCIONAR UN NIVEL DE INTERÉS", estado.errores.nivelInteres)
        assertEquals("DEBE SELECCIONAR UNA AFIRMACIÓN", estado.errores.afirmacion)
    }

    @Test
    fun `con nivel y afirmacion el interes es valido`() {
        // Arrange
        viewModel.onNivelInteresChange("Medio")
        viewModel.onAfirmacionChange(3)

        // Act
        val valido = viewModel.validarInteres()

        // Assert
        assertTrue(valido)
        assertEquals(3, estado.afirmacion)
    }

    // ---------- finalizarRegistro ----------

    @Test
    fun `finalizar guarda en el telefono, avisa y luego sincroniza con el evento activo`() {
        // Arrange
        eventoActivo.seleccionar(EventoActivo(7, "Feria Maipú"))
        llenarFormularioCompleto()
        val guardado = slot<Estudiante>()
        coEvery { repository.insertar(capture(guardado)) } returns Unit
        var avisos = 0

        // Act
        viewModel.finalizarRegistro { avisos++ }

        // Assert
        assertEquals(1, avisos)
        assertEquals(7L, guardado.captured.eventoId)
        assertEquals("12345678-5", guardado.captured.rut)
        assertEquals(Estudiante.ESTADO_PENDIENTE, guardado.captured.estadoSync)
        assertNull(estado.errores.guardado)
        coVerify(exactly = 1) { repository.insertar(any()) }
        coVerify(exactly = 1) { repository.sincronizar(guardado.captured) }
    }

    @Test
    fun `finalizar sin evento activo guarda el cupon sin evento`() {
        // Arrange
        llenarFormularioCompleto()
        val guardado = slot<Estudiante>()
        coEvery { repository.insertar(capture(guardado)) } returns Unit

        // Act
        viewModel.finalizarRegistro { }

        // Assert
        assertNull(guardado.captured.eventoId)
    }

    @Test
    fun `finalizar con error de base de datos muestra mensaje y no avanza`() {
        // Arrange
        llenarFormularioCompleto()
        coEvery { repository.insertar(any()) } throws SQLiteException("disco lleno")
        var avanzo = false

        // Act
        viewModel.finalizarRegistro { avanzo = true }

        // Assert
        assertFalse(avanzo)
        assertEquals("NO SE PUDO GUARDAR. INTENTA DE NUEVO", estado.errores.guardado)
        coVerify(exactly = 0) { repository.sincronizar(any()) }
    }

    @Test
    fun `despues de un error de base de datos se puede volver a intentar`() {
        // Arrange
        llenarFormularioCompleto()
        coEvery { repository.insertar(any()) } throws SQLiteException("bloqueada") andThen Unit
        viewModel.finalizarRegistro { }
        var avanzo = false

        // Act
        viewModel.finalizarRegistro { avanzo = true }

        // Assert
        assertTrue(avanzo)
        assertNull(estado.errores.guardado)
    }

    @Test
    fun `doble toque en Finalizar guarda una sola vez`() {
        // Arrange: el guardado queda "en curso" hasta que lo liberamos
        llenarFormularioCompleto()
        val enCurso = CompletableDeferred<Unit>()
        coEvery { repository.insertar(any()) } coAnswers { enCurso.await() }
        var avisos = 0

        // Act
        viewModel.finalizarRegistro { avisos++ }
        viewModel.finalizarRegistro { avisos++ }
        enCurso.complete(Unit)

        // Assert
        coVerify(exactly = 1) { repository.insertar(any()) }
        assertEquals(1, avisos)
    }

    @Test
    fun `finalizar sin nivel de interes no guarda nada`() {
        // Arrange
        llenarFormularioCompleto()
        viewModel.onNivelInteresChange("")

        // Act
        viewModel.finalizarRegistro { }

        // Assert
        coVerify(exactly = 0) { repository.insertar(any()) }
        assertEquals("DEBE SELECCIONAR UN NIVEL DE INTERÉS", estado.errores.nivelInteres)
    }

    @Test
    fun `si falla la sincronizacion el kiosco igual avanza`() {
        // Arrange: sin conexión, el cupón queda PENDIENTE en el teléfono
        llenarFormularioCompleto()
        coEvery { repository.sincronizar(any()) } returns Result.failure(IllegalStateException("SIN CONEXIÓN"))
        var avanzo = false

        // Act
        viewModel.finalizarRegistro { avanzo = true }

        // Assert
        assertTrue(avanzo)
        assertNull(estado.errores.guardado)
    }

    @Test
    fun `reiniciar formulario deja todo vacio para el siguiente interesado`() {
        // Arrange
        llenarFormularioCompleto()

        // Act
        viewModel.reiniciarFormulario()

        // Assert
        assertEquals(EstudianteUIState(), estado)
    }
}
