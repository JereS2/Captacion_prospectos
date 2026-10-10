package com.example.estudiante.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.estudiante.Rutas
import com.example.estudiante.viewmodel.EstudianteViewModel

@Composable
fun DatosPersonalesScreen(
    navController: NavController,
    viewModel: EstudianteViewModel){

    val estado by viewModel.estado.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        Arrangement.spacedBy(12.dp)
    ) {

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = estado.autorizo,
                onCheckedChange = viewModel::onAutorizoChange
            )
            Spacer(Modifier.width(8.dp))
            Text("Autorizo el uso de mis datos para contactarme") //texto de prueba, debe ser algo más formal/legal
        }

        //RUT
        OutlinedTextField(
            value = estado.rut,
            onValueChange = viewModel::onRutChange,
            label = {Text("Rut")},
            isError = estado.errores.rut != null,
            supportingText = {
                estado.errores.rut?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        //NOMBRE
        OutlinedTextField(
            value = estado.nombre,
            onValueChange = viewModel::onNombreChange,
            label = {Text("Nombre")},
            isError = estado.errores.nombre != null,
            supportingText = {
                estado.errores.nombre?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        //APELLIDOS
        OutlinedTextField(
            value = estado.apellidos,
            onValueChange = viewModel::onApellidosChange,
            label = {Text("Apellidos")},
            isError = estado.errores.apellidos != null,
            supportingText = {
                estado.errores.apellidos?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        //FECHA NACIMIENTO
        OutlinedTextField(
            value = estado.fechaNacimiento,
            onValueChange = viewModel::onFechaNacimientoChange,
            label = {Text("Fecha de nacimiento")},
            isError = estado.errores.fechaNacimiento != null,
            supportingText = {
                estado.errores.fechaNacimiento?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        //GENERO
        OutlinedTextField(
            value = estado.genero,
            onValueChange = viewModel::onGeneroChange,
            label = {Text("Género")},
            isError = estado.errores.genero != null,
            supportingText = {
                estado.errores.genero?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        //COMUNA
        OutlinedTextField(
            value = estado.comuna,
            onValueChange = viewModel::onComunaChange,
            label = {Text("Comuna")},
            isError = estado.errores.comuna != null,
            supportingText = {
                estado.errores.comuna?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        //CELULAR
        OutlinedTextField(
            value = estado.celular,
            onValueChange = viewModel::onCelularChange,
            label = {Text("Celular")},
            isError = estado.errores.celular != null,
            supportingText = {
                estado.errores.celular?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        //EMAIL
        OutlinedTextField(
            value = estado.email,
            onValueChange = viewModel::onEmailChange,
            label = {Text("Email")},
            isError = estado.errores.email != null,
            supportingText = {
                estado.errores.email?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                if (viewModel.validarDatosPersonales()){
                    navController.navigate(Rutas.ACTIVIDAD_ACTUAL)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Continuar")
        }
    }
}