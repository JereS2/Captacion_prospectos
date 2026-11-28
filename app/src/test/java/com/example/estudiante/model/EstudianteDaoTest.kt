package com.example.estudiante.model

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.example.estudiante.util.DatosDePrueba
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Consultas SQL reales del DAO sobre una base Room en memoria (Robolectric). */
@RunWith(AndroidJUnit4::class)
class EstudianteDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: EstudianteDao

    @Before
    fun setUp() {
        val contexto = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(contexto, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.estudianteDao()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `insertar y leer conserva listas de sedes y carreras`() = runTest {
        // Arrange
        val estudiante = DatosDePrueba.estudiante()

        // Act
        dao.insertar(estudiante)
        val leido = dao.obtenerEstudiantes().single()

        // Assert: las listas pasan por el Converter (JSON) y vuelven iguales
        assertEquals(estudiante, leido)
        assertEquals(listOf("Alameda", "Antonio Varas"), leido.sedes)
    }

    @Test
    fun `los cupones se listan del mas reciente al mas antiguo`() = runTest {
        // Arrange
        dao.insertar(DatosDePrueba.estudiante(id = "viejo").copy(fechaCaptura = 1_000))
        dao.insertar(DatosDePrueba.estudiante(id = "nuevo").copy(fechaCaptura = 2_000))

        // Act
        val ids = dao.obtenerEstudiantes().map { it.id }

        // Assert
        assertEquals(listOf("nuevo", "viejo"), ids)
    }

    @Test
    fun `actualizarEstado cambia solo los cupones indicados`() = runTest {
        // Arrange
        listOf("a", "b", "c").forEach { dao.insertar(DatosDePrueba.estudiante(id = it)) }

        // Act
        dao.actualizarEstado(listOf("a", "c"), Estudiante.ESTADO_SINCRONIZADO)

        // Assert
        assertEquals(listOf("b"), dao.obtenerPorEstado(Estudiante.ESTADO_PENDIENTE).map { it.id })
        assertEquals(setOf("a", "c"), dao.obtenerPorEstado(Estudiante.ESTADO_SINCRONIZADO).map { it.id }.toSet())
    }

    @Test
    fun `el contador de pendientes se actualiza solo al sincronizar`() = runTest {
        // Arrange
        dao.insertar(DatosDePrueba.estudiante(id = "a"))

        // Act + Assert: Room vuelve a emitir cada vez que cambia la tabla
        dao.contarPorEstado(Estudiante.ESTADO_PENDIENTE).test {
            assertEquals(1, awaitItem())
            dao.insertar(DatosDePrueba.estudiante(id = "b"))
            assertEquals(2, awaitItem())
            dao.actualizarEstado(listOf("a", "b"), Estudiante.ESTADO_SINCRONIZADO)
            assertEquals(0, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `insertar con el mismo id reemplaza y eliminar lo borra`() = runTest {
        // Arrange
        val original = DatosDePrueba.estudiante()
        dao.insertar(original)

        // Act
        dao.insertar(original.copy(nombre = "Camila Andrea"))
        val trasReemplazo = dao.obtenerEstudiantes()
        dao.eliminar(original)

        // Assert
        assertEquals("Camila Andrea", trasReemplazo.single().nombre)
        assertEquals(emptyList<Estudiante>(), dao.obtenerEstudiantes())
    }

    @Test
    fun `la migracion 1 a 2 agrega la columna eventoId`() {
        // Arrange
        val baseV1 = mockk<SupportSQLiteDatabase>(relaxed = true)

        // Act
        AppDatabase.MIGRACION_1_2.migrate(baseV1)

        // Assert
        verify { baseV1.execSQL("ALTER TABLE estudiantes ADD COLUMN eventoId INTEGER") }
    }

    @Test
    fun `getDatabase entrega siempre la misma instancia`() {
        // Arrange
        val contexto = ApplicationProvider.getApplicationContext<Context>()

        // Act
        val primera = AppDatabase.getDatabase(contexto)
        val segunda = AppDatabase.getDatabase(contexto)

        // Assert
        assertSame(primera, segunda)
    }
}
