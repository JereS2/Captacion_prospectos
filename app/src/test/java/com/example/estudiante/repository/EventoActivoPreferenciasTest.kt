package com.example.estudiante.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.estudiante.AppContainer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EventoActivoPreferenciasTest {

    private val contexto = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `sin seleccion no hay evento activo`() {
        // Act
        val store = EventoActivoPreferencias(contexto)

        // Assert
        assertNull(store.eventoActivo.value)
    }

    @Test
    fun `el evento elegido se mantiene al cerrar y abrir la app`() {
        // Arrange
        EventoActivoPreferencias(contexto).seleccionar(EventoActivo(4, "Feria Puente Alto"))

        // Act: una instancia nueva lee lo guardado en SharedPreferences
        val alReabrir = EventoActivoPreferencias(contexto)

        // Assert
        assertEquals(EventoActivo(4, "Feria Puente Alto"), alReabrir.eventoActivo.value)
    }

    @Test
    fun `quitar el evento activo lo borra tambien de lo guardado`() {
        // Arrange
        val store = EventoActivoPreferencias(contexto)
        store.seleccionar(EventoActivo(4, "Feria Puente Alto"))

        // Act
        store.seleccionar(null)

        // Assert
        assertNull(store.eventoActivo.value)
        assertNull(EventoActivoPreferencias(contexto).eventoActivo.value)
    }

    @Test
    fun `el contenedor crea cada dependencia una sola vez`() {
        // Arrange
        val contenedor = AppContainer(contexto)

        // Act + Assert: así toda la app comparte la misma caché de feriados y el mismo evento activo
        assertSame(contenedor.prospectoRepository, contenedor.prospectoRepository)
        assertSame(contenedor.eventoRepository, contenedor.eventoRepository)
        assertSame(contenedor.feriadosRepository, contenedor.feriadosRepository)
        assertSame(contenedor.eventoActivoStore, contenedor.eventoActivoStore)
    }
}
