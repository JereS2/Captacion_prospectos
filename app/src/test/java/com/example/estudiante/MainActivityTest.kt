package com.example.estudiante

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Abre la app real (Application, contenedor de dependencias y Room) y recorre la navegación
 * del kiosco. No entra a las pantallas que llaman a los microservicios.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h1800dp")
class MainActivityTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `la app abre en el primer paso del kiosco`() {
        // Assert
        compose.onNodeWithText("PASO 1 DE 6").assertExists()
        compose.onNodeWithText("¡Hola!").assertExists()
    }

    @Test
    fun `se puede avanzar por los pasos del kiosco y volver`() {
        // Act
        compose.onNodeWithText("Sí, autorizo").performClick()
        compose.onNodeWithText("Continuar").performClick()

        // Assert
        compose.onNodeWithText("PASO 2 DE 6").assertExists()

        // Act
        compose.onNodeWithText("Atrás").performClick()

        // Assert
        compose.onNodeWithText("PASO 1 DE 6").assertExists()
    }

    @Test
    fun `el engranaje abre el panel con los datos locales y la flecha vuelve al kiosco`() {
        // Act
        compose.onNodeWithContentDescription("Administración").performClick()

        // Assert: el contador sale de la base Room real (vacía en la prueba)
        compose.onNodeWithText("Todos los cupones de este equipo están en el servidor.").assertExists()

        // Act
        compose.onNodeWithContentDescription("Volver").performClick()

        // Assert
        compose.onNodeWithText("¡Hola!").assertExists()
    }
}
