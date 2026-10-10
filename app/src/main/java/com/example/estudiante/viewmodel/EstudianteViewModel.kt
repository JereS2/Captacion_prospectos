package com.example.estudiante.viewmodel

import androidx.lifecycle.ViewModel
import com.example.estudiante.model.EstudianteErrores
import com.example.estudiante.model.EstudianteUIState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

class EstudianteViewModel : ViewModel() {
    private val _estado = MutableStateFlow(EstudianteUIState())
    val estado : StateFlow<EstudianteUIState> = _estado

    fun onAutorizoChange(valor : Boolean){
        _estado.update {it.copy(autorizo = valor)}
    }

    fun onRutChange (valor : String) {
        _estado.update { it.copy(rut = valor, errores = it.errores.copy(rut = null)) }
    }

    fun onNombreChange (valor : String) {
        _estado.update { it.copy(nombre = valor, errores = it.errores.copy(nombre = null)) }
    }

    fun onApellidosChange (valor : String) {
        _estado.update { it.copy(apellidos = valor, errores = it.errores.copy(apellidos = null)) }
    }

    fun onFechaNacimientoChange (valor : String) {
        _estado.update { it.copy(fechaNacimiento = valor, errores = it.errores.copy(fechaNacimiento = null)) }
    }

    fun onGeneroChange (valor : String) {
        _estado.update { it.copy(genero = valor, errores = it.errores.copy(genero = null)) }
    }

    fun onComunaChange (valor : String) {
        _estado.update { it.copy(comuna = valor, errores = it.errores.copy(comuna = null)) }
    }

    fun onCelularChange (valor : String) {
        _estado.update { it.copy(celular = valor, errores = it.errores.copy(celular = null)) }
    }

    fun onEmailChange (valor : String) {
        _estado.update { it.copy(email = valor, errores = it.errores.copy(email = null)) }
    }

    fun validarDatosPersonales(): Boolean {
        val estadoActual = _estado.value
        val errores = EstudianteErrores(
            rut = if(estadoActual.rut.isBlank()) "NO PUEDE ESTAR VACÍO" else null,
            nombre = if (estadoActual.nombre.isBlank()) "NO PUEDE ESTAR VACÍO" else null,
            apellidos = if (estadoActual.apellidos.isBlank()) "NO PUEDE ESTAR VACÍO" else null,
            email = if (!estadoActual.email.contains("@")) "CORREO INVÁLIDO" else null,
            celular = if (estadoActual.celular.isBlank()) "NO PUEDE ESTAR VACÍO" else null,
        )
        val hayErrores = listOfNotNull(
            errores.nombre,
            errores.email,
        ).isNotEmpty()

        _estado.update { it.copy(errores = errores) }

        return !hayErrores
    }
}