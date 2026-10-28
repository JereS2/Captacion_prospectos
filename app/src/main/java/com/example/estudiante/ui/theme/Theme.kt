package com.example.estudiante.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = AzulClaro,
    onPrimary = AzulSobreClaro,
    primaryContainer = AzulContenedorOscuro,
    onPrimaryContainer = AzulContenedor,
    secondary = AmbarClaro,
    onSecondary = AmbarSobreClaro,
    secondaryContainer = AmbarContenedorOscuro,
    onSecondaryContainer = AmbarContenedor,
    background = FondoOscuro,
    onBackground = TextoOscuro,
    surface = SuperficieOscura,
    onSurface = TextoOscuro,
    surfaceVariant = SuperficieVarianteOscura,
    onSurfaceVariant = TextoSecundarioOscuro,
    outline = BordeOscuro,
    outlineVariant = BordeSuaveOscuro
)

private val LightColorScheme = lightColorScheme(
    primary = Azul,
    onPrimary = Color.White,
    primaryContainer = AzulContenedor,
    onPrimaryContainer = AzulOscuroTexto,
    secondary = Ambar,
    onSecondary = Color.White,
    secondaryContainer = AmbarContenedor,
    onSecondaryContainer = AmbarOscuroTexto,
    background = FondoClaro,
    onBackground = TextoClaro,
    surface = SuperficieClara,
    onSurface = TextoClaro,
    surfaceVariant = SuperficieVariante,
    onSurfaceVariant = TextoSecundarioClaro,
    outline = BordeClaro,
    outlineVariant = BordeSuaveClaro
)

// Esquinas redondeadas para campos, botones y tarjetas
private val Formas = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun EstudianteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Desactivado para que la app use siempre su propia paleta y no la del fondo de pantalla
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Formas,
        content = content
    )
}
