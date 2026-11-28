package com.example.estudiante.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.estudiante.ui.theme.AcentoEncabezado
import com.example.estudiante.ui.theme.EncabezadoFin
import com.example.estudiante.ui.theme.EncabezadoInicio

// Cantidad total de pasos del formulario (sin contar la pantalla final). Actualizar al agregar pantallas.
const val TOTAL_PASOS = 6

// Estructura común de todas las pantallas: encabezado, contenido con scroll y botones abajo.
// Con desplazable = false el contenido no tiene scroll ni márgenes propios (para usar un LazyColumn).
// "accion" es un botón opcional en la esquina del encabezado (ej: acceso a administración).
@Composable
fun PantallaFormulario(
    paso: Int,
    titulo: String,
    subtitulo: String,
    barraInferior: @Composable () -> Unit,
    desplazable: Boolean = true,
    accion: (@Composable () -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        Encabezado(paso, titulo, subtitulo, accion)
        if (desplazable) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = contenido
            )
        } else {
            Column(Modifier.weight(1f), content = contenido)
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp
        ) {
            Box(
                Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                barraInferior()
            }
        }
    }
}

// Franja superior con degradado, indicador de paso y barra de progreso
@Composable
private fun Encabezado(paso: Int, titulo: String, subtitulo: String, accion: (@Composable () -> Unit)?) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(EncabezadoInicio, EncabezadoFin)))
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "PASO $paso DE $TOTAL_PASOS",
                style = MaterialTheme.typography.labelMedium,
                color = AcentoEncabezado,
                modifier = Modifier.weight(1f)
            )
            accion?.invoke()
        }
        Spacer(Modifier.height(6.dp))
        Text(titulo, style = MaterialTheme.typography.headlineSmall, color = Color.White)
        Spacer(Modifier.height(4.dp))
        Text(
            subtitulo,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.8f)
        )
        Spacer(Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { paso.toFloat() / TOTAL_PASOS },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
            color = AcentoEncabezado,
            trackColor = Color.White.copy(alpha = 0.2f),
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
    }
}

// Tarjeta blanca que agrupa campos relacionados bajo un título con ícono
@Composable
fun SeccionTarjeta(
    titulo: String,
    icono: ImageVector,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icono,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(titulo, style = MaterialTheme.typography.titleMedium)
            }
            contenido()
        }
    }
}

// Campo de texto con ícono, esquinas redondeadas y mensaje de error solo cuando corresponde.
// Si se entrega alHacerClic, el campo es de solo lectura y responde al toque (ej: fecha).
@Composable
fun CampoTexto(
    valor: String,
    alCambiar: (String) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    error: String?,
    tipoTeclado: KeyboardType = KeyboardType.Text,
    iconoFinal: ImageVector? = null,
    alHacerClic: (() -> Unit)? = null
) {
    Box(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = valor,
            onValueChange = alCambiar,
            label = { Text(etiqueta) },
            leadingIcon = { Icon(icono, contentDescription = null) },
            trailingIcon = iconoFinal?.let { { Icon(it, contentDescription = null) } },
            readOnly = alHacerClic != null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = tipoTeclado),
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        )
        if (alHacerClic != null) {
            // Capa invisible para capturar el clic sin abrir el teclado
            Box(
                Modifier
                    .matchParentSize()
                    .clickable(onClick = alHacerClic)
            )
        }
    }
}

// Lista vertical de opciones tipo tarjeta: la seleccionada se resalta con el color principal.
// "titulo" y "detalle" permiten mostrar un texto distinto al valor guardado.
@Composable
fun OpcionesSeleccion(
    opciones: List<String>,
    seleccionada: String,
    alSeleccionar: (String) -> Unit,
    error: String?,
    titulo: (String) -> String = { it },
    detalle: (String) -> String? = { null }
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        opciones.forEach { opcion ->
            val marcada = opcion == seleccionada
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (marcada) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    if (marcada) 2.dp else 1.dp,
                    when {
                        marcada -> MaterialTheme.colorScheme.primary
                        error != null -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .selectable(
                        selected = marcada,
                        onClick = { alSeleccionar(opcion) },
                        role = Role.RadioButton
                    )
            ) {
                Row(
                    Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = marcada, onClick = null, modifier = Modifier.padding(8.dp))
                    Column(Modifier.padding(end = 8.dp)) {
                        Text(
                            titulo(opcion),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (marcada) FontWeight.SemiBold else FontWeight.Normal
                        )
                        detalle(opcion)?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        error?.let { MensajeError(it) }
    }
}

// Casilla tipo tarjeta para selección múltiple (ej: sedes, carreras).
// "extra" permite agregar algo al final de la fila, como la prioridad.
@Composable
fun OpcionCasilla(
    texto: String,
    marcada: Boolean,
    alCambiar: () -> Unit,
    habilitada: Boolean = true,
    extra: @Composable (() -> Unit)? = null
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (marcada) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (marcada) 2.dp else 1.dp,
            if (marcada) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .toggleable(
                value = marcada,
                enabled = habilitada,
                onValueChange = { alCambiar() },
                role = Role.Checkbox
            )
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = marcada, onCheckedChange = null, enabled = habilitada, modifier = Modifier.padding(8.dp))
            Text(
                texto,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (marcada) FontWeight.SemiBold else FontWeight.Normal,
                color = if (habilitada) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp)
            )
            extra?.invoke()
        }
    }
}

// Opciones cortas en una sola fila (ej: género)
@Composable
fun OpcionesEnFila(
    opciones: List<String>,
    seleccionada: String,
    alSeleccionar: (String) -> Unit,
    error: String?
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            opciones.forEach { opcion ->
                val marcada = opcion == seleccionada
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (marcada) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface,
                    contentColor = if (marcada) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(
                        1.dp,
                        when {
                            marcada -> MaterialTheme.colorScheme.primary
                            error != null -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.outline
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .selectable(
                            selected = marcada,
                            onClick = { alSeleccionar(opcion) },
                            role = Role.RadioButton
                        )
                ) {
                    Text(
                        opcion,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (marcada) FontWeight.SemiBold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp)
                    )
                }
            }
        }
        error?.let { MensajeError(it) }
    }
}

@Composable
fun MensajeError(texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Filled.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(texto, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}

// Botones "Atrás" y "Continuar" de la barra inferior
@Composable
fun BotonesNavegacion(
    alVolver: () -> Unit,
    alContinuar: () -> Unit,
    textoContinuar: String = "Continuar",
    iconoContinuar: ImageVector = Icons.AutoMirrored.Filled.ArrowForward
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = alVolver,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Atrás")
        }
        BotonContinuar(alContinuar, Modifier.weight(1.4f), texto = textoContinuar, icono = iconoContinuar)
    }
}

@Composable
fun BotonContinuar(
    alContinuar: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    texto: String = "Continuar",
    icono: ImageVector = Icons.AutoMirrored.Filled.ArrowForward
) {
    Button(
        onClick = alContinuar,
        enabled = habilitado,
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        modifier = modifier.height(52.dp)
    ) {
        Text(texto)
        Spacer(Modifier.width(8.dp))
        Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
    }
}
