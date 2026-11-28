package com.example.estudiante.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UiStateTest {

    @Test
    fun `un Result exitoso se convierte en Success con los datos`() {
        // Act
        val estado = Result.success(listOf(1, 2)).aUiState()

        // Assert
        assertEquals(UiState.Success(listOf(1, 2)), estado)
        assertEquals(listOf(1, 2), estado.datosOrNull())
    }

    @Test
    fun `un Result fallido se convierte en Error con su mensaje`() {
        // Act
        val estado = Result.failure<Int>(IllegalStateException("SIN CONEXIÓN")).aUiState()

        // Assert
        assertEquals(UiState.Error("SIN CONEXIÓN"), estado)
        assertNull(estado.datosOrNull())
    }

    @Test
    fun `un error sin mensaje muestra un texto generico`() {
        // Act
        val estado = Result.failure<Int>(IllegalStateException()).aUiState()

        // Assert
        assertEquals(UiState.Error("OCURRIÓ UN ERROR INESPERADO"), estado)
    }
}
