package com.example.estudiante.viewmodel

import android.database.sqlite.SQLiteException
import androidx.lifecycle.viewModelScope
import com.example.estudiante.repository.EventoActivoStore
import com.example.estudiante.repository.ProspectoRepository
import com.example.estudiante.repository.aEstudiante
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Formulario del kiosco: los 6 pasos y sus validaciones vienen de FormularioViewModel.
class EstudianteViewModel(
    private val repository: ProspectoRepository,
    private val eventoActivoStore: EventoActivoStore
) : FormularioViewModel() {

    private var guardando = false

    fun finalizarRegistro(onGuardado: () -> Unit) {
        if (guardando || !validarInteres()) return
        guardando = true
        val actual = _estado.value

        // El cupón queda asociado al evento activo al momento de finalizar
        val estudiante = actual.aEstudiante(eventoActivoStore.eventoActivo.value?.id)

        viewModelScope.launch {
            // 1) Primero siempre en el teléfono: el kiosco funciona aunque no haya red
            val exito = try {
                repository.insertar(estudiante)
                true
            } catch (e: SQLiteException) {
                false
            }
            guardando = false

            if (exito) {
                _estado.update { it.copy(errores = it.errores.copy(guardado = null)) }
                onGuardado()
                // 2) Después se intenta enviar, sin hacer esperar al interesado.
                // Si falla, el cupón sigue PENDIENTE y se envía con "Sincronizar pendientes".
                repository.sincronizar(estudiante)
            } else {
                _estado.update {
                    it.copy(errores = it.errores.copy(guardado = "NO SE PUDO GUARDAR. INTENTA DE NUEVO"))
                }
            }
        }
    }
}
