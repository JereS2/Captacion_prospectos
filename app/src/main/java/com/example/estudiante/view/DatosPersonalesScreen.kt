package com.example.estudiante.view

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PhoneIphone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.viewmodel.EstudianteUIState
import com.example.estudiante.viewmodel.EstudianteViewModel
import com.example.estudiante.viewmodel.FormularioViewModel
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

    PantallaFormulario(
        paso = 2,
        titulo = "Datos personales",
        subtitulo = "Cuéntanos un poco sobre ti.",
        barraInferior = {
            BotonesNavegacion(
                alVolver = { navController.popBackStack() },
                alContinuar = {
                    if (viewModel.validarDatosPersonales()) {
                        navController.navigate(Rutas.ACTIVIDAD_ACTUAL)
                    }
                }
            )
        }
    ) {
        CamposDatosPersonales(estado, viewModel)

        Spacer(Modifier.height(4.dp))
    }
}

// Campos del paso 2. Los usa también la edición de prospectos del administrador,
// por eso reciben cualquier FormularioViewModel.
@Composable
fun CamposDatosPersonales(estado: EstudianteUIState, viewModel: FormularioViewModel) {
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
        formatoVisual.format(Date(estado.fechaNacimiento))
    } else {
        ""
    }

    SeccionTarjeta(titulo = "Identificación", icono = Icons.Outlined.Person) {
        // RUT: teclado normal porque puede terminar en K
        CampoTexto(
            valor = estado.rut,
            alCambiar = viewModel::onRutChange,
            etiqueta = "Rut (ej: 12345678-9)",
            icono = Icons.Outlined.Badge,
            error = estado.errores.rut
        )

        CampoTexto(
            valor = estado.nombre,
            alCambiar = viewModel::onNombreChange,
            etiqueta = "Nombre",
            icono = Icons.Outlined.PersonOutline,
            error = estado.errores.nombre
        )

        CampoTexto(
            valor = estado.apellidos,
            alCambiar = viewModel::onApellidosChange,
            etiqueta = "Apellidos",
            icono = Icons.Outlined.PersonOutline,
            error = estado.errores.apellidos
        )

        CampoTexto(
            valor = textoFechaVisual,
            alCambiar = { },
            etiqueta = "Fecha de nacimiento",
            icono = Icons.Outlined.Cake,
            error = estado.errores.fechaNacimiento,
            iconoFinal = Icons.Outlined.DateRange,
            alHacerClic = { datePickerDialog.show() }
        )
    }

    SeccionTarjeta(titulo = "Género", icono = Icons.Outlined.Face) {
        OpcionesEnFila(
            opciones = listOf("Femenino", "Masculino", "No indica"),
            seleccionada = estado.genero,
            alSeleccionar = viewModel::onGeneroChange,
            error = estado.errores.genero
        )
    }

    SeccionTarjeta(titulo = "Contacto", icono = Icons.Outlined.ContactPhone) {
        CampoTexto(
            valor = estado.comuna,
            alCambiar = viewModel::onComunaChange,
            etiqueta = "Comuna donde vives",
            icono = Icons.Outlined.Home,
            error = estado.errores.comuna
        )

        // Muestra el teclado numérico
        CampoTexto(
            valor = estado.celular,
            alCambiar = viewModel::onCelularChange,
            etiqueta = "Celular (ej: 912345678)",
            icono = Icons.Outlined.PhoneIphone,
            error = estado.errores.celular,
            tipoTeclado = KeyboardType.Phone
        )

        // Muestra el teclado con @
        CampoTexto(
            valor = estado.email,
            alCambiar = viewModel::onEmailChange,
            etiqueta = "E-mail",
            icono = Icons.Outlined.AlternateEmail,
            error = estado.errores.email,
            tipoTeclado = KeyboardType.Email
        )
    }
}
