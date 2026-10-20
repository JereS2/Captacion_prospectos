package com.example.estudiante.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.viewmodel.EstudianteViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DatosPersonalesScreen(
    navController: NavController,
    viewModel: EstudianteViewModel
) {
    val estado by viewModel.estado.collectAsState()
    val contexto = LocalContext.current

    // Configuración del DatePickerDialog para manejar la fecha en milisegundos (Long)
    val calendario = Calendar.getInstance()
    estado.fechaNacimiento?.let { calendario.timeInMillis = it }

    val datePickerDialog = android.app.DatePickerDialog(
        contexto,
        { _, anio, mes, dia ->
            val fechaSeleccionada = Calendar.getInstance().apply {
                set(anio, mes, dia)
            }
            viewModel.onFechaNacimientoChange(fechaSeleccionada.timeInMillis)
        },
        calendario.get(Calendar.YEAR),
        calendario.get(Calendar.MONTH),
        calendario.get(Calendar.DAY_OF_MONTH)
    ).apply {
        // No deja elegir fechas posteriores a hoy en el calendario
        datePicker.maxDate = System.currentTimeMillis()
    }

    // Formateador para mostrar la fecha visualmente en el campo de texto
    val formatoVisual = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    val textoFechaVisual = if (estado.fechaNacimiento != null) {
        formatoVisual.format(Date(estado.fechaNacimiento!!))
    } else {
        ""
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        Arrangement.spacedBy(12.dp)
    ) {
        Text("DATOS PERSONALES", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        // RUT
        OutlinedTextField(
            value = estado.rut,
            onValueChange = viewModel::onRutChange,
            label = { Text("Rut") },
            // Teclado normal porque el RUT puede terminar en K
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            singleLine = true,
            isError = estado.errores.rut != null,
            supportingText = { estado.errores.rut?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
            modifier = Modifier.fillMaxWidth()
        )

        // NOMBRE
        OutlinedTextField(
            value = estado.nombre,
            onValueChange = viewModel::onNombreChange,
            label = { Text("Nombre") },
            isError = estado.errores.nombre != null,
            supportingText = { estado.errores.nombre?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
            modifier = Modifier.fillMaxWidth()
        )

        // APELLIDOS
        OutlinedTextField(
            value = estado.apellidos,
            onValueChange = viewModel::onApellidosChange,
            label = { Text("Apellidos") },
            isError = estado.errores.apellidos != null,
            supportingText = { estado.errores.apellidos?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
            modifier = Modifier.fillMaxWidth()
        )

        // FECHA NACIMIENTO
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = textoFechaVisual,
                onValueChange = { },
                label = { Text("Fecha de nacimiento") },
                readOnly = true,
                trailingIcon = {
                    Icon(Icons.Default.DateRange, contentDescription = "Seleccionar fecha")
                },
                isError = estado.errores.fechaNacimiento != null,
                supportingText = { estado.errores.fechaNacimiento?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
                modifier = Modifier.fillMaxWidth()
            )
            // Capa invisible para capturar el clic sin abrir el teclado
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable { datePickerDialog.show() }
            )
        }

        // GÉNERO
        Text("Género", style = MaterialTheme.typography.bodyLarge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val opcionesGenero = listOf("Femenino", "Masculino", "No indica")
            opcionesGenero.forEach { opcion ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = (estado.genero == opcion),
                        onClick = { viewModel.onGeneroChange(opcion) }
                    )
                    Text(text = opcion, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        estado.errores.genero?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 16.dp))
        }

        // COMUNA
        OutlinedTextField(
            value = estado.comuna,
            onValueChange = viewModel::onComunaChange,
            label = { Text("Comuna donde vives") },
            isError = estado.errores.comuna != null,
            supportingText = { estado.errores.comuna?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
            modifier = Modifier.fillMaxWidth()
        )

        // CELULAR
        OutlinedTextField(
            value = estado.celular,
            onValueChange = viewModel::onCelularChange,
            label = { Text("Celular") },
            // Muestra el teclado numérico
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            isError = estado.errores.celular != null,
            supportingText = { estado.errores.celular?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
            modifier = Modifier.fillMaxWidth()
        )

        // EMAIL
        OutlinedTextField(
            value = estado.email,
            onValueChange = viewModel::onEmailChange,
            label = { Text("E-mail") },
            // Muestra el teclado con @
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            isError = estado.errores.email != null,
            supportingText = { estado.errores.email?.let { Text(it, color = MaterialTheme.colorScheme.error) } },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Button(onClick = { navController.popBackStack() }) {
                Text("Atrás")
            }
            Button(
                onClick = {
                    if (viewModel.validarDatosPersonales()) {
                        navController.navigate(Rutas.ACTIVIDAD_ACTUAL)
                    }
                }
            ) {
                Text("Continuar")
            }
        }
    }
}