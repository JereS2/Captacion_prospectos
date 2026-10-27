package com.example.estudiante.viewmodel

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.estudiante.model.CatalogoCarreras
import com.example.estudiante.repository.EstudianteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Collections
import com.example.estudiante.model.Estudiante

class EstudianteViewModel(private val repository: EstudianteRepository) : ViewModel() {
    private val _estado = MutableStateFlow(EstudianteUIState())
    val estado : StateFlow<EstudianteUIState> = _estado

    // Edad mínima y máxima permitida para inscribirse
    private val edadMinima = 17
    private val edadMaxima = 100

    //Autorización
    fun onAutorizoChange(valor : Boolean){
        _estado.update {it.copy(autorizo = valor)}
    }

    //Datos personales

    // Mientras se escribe, cada función deja pasar solo los caracteres permitidos.
    // Así el usuario no puede escribir, por ejemplo, letras en el celular.

    fun onRutChange (valor : String) {
        // Solo números, K y un guion. Máximo 9 dígitos (ej: 12345678-9)
        val limpio = valor.filter { it.isDigit() || it == '-' || it == 'k' || it == 'K' }.uppercase()
        if (limpio.count { it != '-' } > 9 || limpio.count { it == '-' } > 1) return
        _estado.update { it.copy(rut = limpio, errores = it.errores.copy(rut = null)) }
    }

    fun onNombreChange (valor : String) {
        // Solo letras y espacios, máximo 50 caracteres
        val limpio = soloLetras(valor).take(50)
        _estado.update { it.copy(nombre = limpio, errores = it.errores.copy(nombre = null)) }
    }

    fun onApellidosChange (valor : String) {
        // Solo letras y espacios, máximo 50 caracteres
        val limpio = soloLetras(valor).take(50)
        _estado.update { it.copy(apellidos = limpio, errores = it.errores.copy(apellidos = null)) }
    }

    fun onFechaNacimientoChange (valor : Long?) {
        _estado.update { it.copy(fechaNacimiento = valor, errores = it.errores.copy(fechaNacimiento = null)) }
    }

    fun onGeneroChange (valor : String) {
        _estado.update { it.copy(genero = valor, errores = it.errores.copy(genero = null)) }
    }

    fun onComunaChange (valor : String) {
        // Solo letras y espacios, máximo 40 caracteres
        val limpio = soloLetras(valor).take(40)
        _estado.update { it.copy(comuna = limpio, errores = it.errores.copy(comuna = null)) }
    }

    fun onCelularChange (valor : String) {
        // Solo números, máximo 9 (ej: 912345678)
        val limpio = valor.filter { it.isDigit() }.take(9)
        _estado.update { it.copy(celular = limpio, errores = it.errores.copy(celular = null)) }
    }

    fun onEmailChange (valor : String) {
        // El correo no lleva espacios, así que se quitan
        val limpio = valor.filter { !it.isWhitespace() }.take(80)
        _estado.update { it.copy(email = limpio, errores = it.errores.copy(email = null)) }
    }

    //Actividad actual
    fun onActividadActualChange(valor: String) {
        _estado.update { it.copy(actividadActual = valor, errores = it.errores.copy(actividadActual = null)) }
    }

    fun onOtraActividadChange(valor: String) {
        // Texto libre, pero con un máximo de 60 caracteres
        _estado.update { it.copy(otraActividad = valor.take(60), errores = it.errores.copy(actividadActual = null)) }
    }

    fun onEstablecimientoChange(valor: String) {
        // Se permiten números porque hay colegios como "Liceo A-123". Máximo 80 caracteres
        _estado.update { it.copy(establecimiento = valor.take(80), errores = it.errores.copy(establecimiento = null)) }
    }

    fun onComunaEstablecimientoChange(valor: String) {
        // Solo letras y espacios, máximo 40 caracteres
        val limpio = soloLetras(valor).take(40)
        _estado.update { it.copy(comunaEstablecimiento = limpio, errores = it.errores.copy(comunaEstablecimiento = null)) }
    }

    fun onJornadaChange(valor: String) {
        _estado.update { it.copy(jornada = valor, errores = it.errores.copy(jornada = null)) }
    }

    //Sedes de interés
    fun onSedeChange(sede: String) {
        _estado.update { actual ->
            val nuevas = if (sede in actual.sedes) actual.sedes - sede else actual.sedes + sede
            actual.copy(sedes = nuevas, errores = actual.errores.copy(sedes = null))
        }
    }

    //Carreras de interés
    fun onCarreraToggle(id: String) {
        _estado.update { actual ->
            val nuevas = when {
                id in actual.carreras -> actual.carreras - id
                actual.carreras.size < CatalogoCarreras.MAXIMO -> actual.carreras + id
                else -> actual.carreras
            }
            actual.copy(carreras = nuevas, errores = actual.errores.copy(carreras = null))
        }
    }

    fun onCarreraMover(id: String, desplazamiento: Int) {
        _estado.update { actual ->
            val lista = actual.carreras.toMutableList()
            val i = lista.indexOf(id)
            val j = i + desplazamiento
            if (i == -1 || j !in lista.indices) return@update actual
            Collections.swap(lista, i, j)
            actual.copy(carreras = lista)
        }
    }

    //Nivel de interés y afirmación
    fun onNivelInteresChange(valor: String) {
        _estado.update { it.copy(nivelInteres = valor, errores = it.errores.copy(nivelInteres = null)) }
    }

    fun onAfirmacionChange(valor: Int) {
        _estado.update { it.copy(afirmacion = valor, errores = it.errores.copy(afirmacion = null)) }
    }

    // Se llama al presionar "Continuar" en Datos Personales.
    // Revisa cada campo y, si algo está mal, guarda el mensaje que se mostrará bajo el campo.
    // Devuelve true solo si todo está correcto.
    fun validarDatosPersonales(): Boolean {
        val e = _estado.value
        val errores = e.errores.copy(
            // Formato 12345678-9 o 12345678-K, y además el dígito verificador debe ser correcto
            rut = if (e.rut.isBlank()) "NO PUEDE ESTAR VACÍO"
                else if (!e.rut.matches(Regex("""^\d{7,8}-[\dkK]$"""))) "FORMATO: 12345678-9"
                else if (!rutEsValido(e.rut)) "RUT INVÁLIDO"
                else null,
            nombre = if (e.nombre.isBlank()) "NO PUEDE ESTAR VACÍO"
                else if (e.nombre.trim().length < 2) "DEBE TENER AL MENOS 2 LETRAS"
                else null,
            apellidos = if (e.apellidos.isBlank()) "NO PUEDE ESTAR VACÍO"
                else if (e.apellidos.trim().length < 2) "DEBE TENER AL MENOS 2 LETRAS"
                else null,
            fechaNacimiento = if (e.fechaNacimiento == null) "DEBE SELECCIONAR FECHA"
                else if (e.fechaNacimiento > System.currentTimeMillis()) "FECHA NO PUEDE SER FUTURA"
                else if (calcularEdad(e.fechaNacimiento) < edadMinima) "DEBES TENER AL MENOS $edadMinima AÑOS"
                else if (calcularEdad(e.fechaNacimiento) > edadMaxima) "FECHA NO VÁLIDA"
                else null,
            genero = if (e.genero.isBlank()) "DEBE SELECCIONAR GÉNERO" else null,
            comuna = if (e.comuna.isBlank()) "NO PUEDE ESTAR VACÍO"
                else if (e.comuna.trim().length < 3) "COMUNA NO VÁLIDA"
                else null,
            // 9 dígitos y debe empezar con 9, ej: 912345678
            celular = if (e.celular.isBlank()) "NO PUEDE ESTAR VACÍO"
                else if (!e.celular.matches(Regex("""^9\d{8}$"""))) "DEBE TENER 9 DÍGITOS Y EMPEZAR CON 9"
                else null,
            // Debe tener la forma algo@algo.algo
            email = if (e.email.isBlank()) "NO PUEDE ESTAR VACÍO"
                else if (!e.email.matches(Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$"""))) "CORREO INVÁLIDO"
                else null
        )
        _estado.update { it.copy(errores = errores) }

        // Si no quedó ningún mensaje de error, se puede avanzar
        return listOfNotNull(
            errores.rut, errores.nombre, errores.apellidos, errores.fechaNacimiento,
            errores.genero, errores.comuna, errores.celular, errores.email
        ).isEmpty()
    }

    // Se llama al presionar "Continuar" en Actividad Actual. Funciona igual que la anterior.
    fun validarActividadActual(): Boolean {
        val e = _estado.value
        val errores = e.errores.copy(
            // Si eligió "Otra", debe escribir cuál es
            actividadActual = if (e.actividadActual.isBlank()) "DEBE SELECCIONAR UNA OPCIÓN"
                else if (e.actividadActual == "Otra" && e.otraActividad.isBlank()) "DEBE ESPECIFICAR LA ACTIVIDAD"
                else if (e.actividadActual == "Otra" && e.otraActividad.trim().length < 3) "DESCRIBE MEJOR TU ACTIVIDAD"
                else null,
            establecimiento = if (e.establecimiento.isBlank()) "NO PUEDE ESTAR VACÍO"
                else if (e.establecimiento.trim().length < 3) "NOMBRE MUY CORTO"
                else if (!e.establecimiento.any { it.isLetter() }) "DEBE CONTENER LETRAS"
                else null,
            comunaEstablecimiento = if (e.comunaEstablecimiento.isBlank()) "NO PUEDE ESTAR VACÍO"
                else if (e.comunaEstablecimiento.trim().length < 3) "COMUNA NO VÁLIDA"
                else null,
            jornada = if (e.jornada.isBlank()) "DEBE SELECCIONAR UNA JORNADA" else null
        )
        _estado.update { it.copy(errores = errores) }

        return listOfNotNull(
            errores.actividadActual, errores.establecimiento,
            errores.comunaEstablecimiento, errores.jornada
        ).isEmpty()
    }

    fun validarSedes(): Boolean {
        val error = if (_estado.value.sedes.isEmpty()) "DEBE ELEGIR AL MENOS UNA SEDE" else null
        _estado.update { it.copy(errores = it.errores.copy(sedes = error)) }
        return error == null
    }

    fun validarCarreras(): Boolean {
        val error = if (_estado.value.carreras.isEmpty()) "DEBE ELEGIR AL MENOS UNA CARRERA" else null
        _estado.update { it.copy(errores = it.errores.copy(carreras = error)) }
        return error == null
    }

    fun validarInteres(): Boolean {
        val e = _estado.value
        val errores = e.errores.copy(
            nivelInteres = if (e.nivelInteres.isBlank()) "DEBE SELECCIONAR UN NIVEL DE INTERÉS" else null,
            afirmacion = if (e.afirmacion == null) "DEBE SELECCIONAR UNA AFIRMACIÓN" else null
        )
        _estado.update { it.copy(errores = errores) }

        return listOfNotNull(errores.nivelInteres, errores.afirmacion).isEmpty()
    }

    // Deja todo el formulario vacío para el siguiente interesado
    fun reiniciarFormulario() {
        _estado.value = EstudianteUIState()
    }

    // ---------- Funciones de ayuda ----------

    // Deja solo letras (incluye tildes y ñ) y espacios
    private fun soloLetras(valor: String): String =
        valor.filter { it.isLetter() || it == ' ' }

    // Revisa que el último dígito del RUT (el que va después del guion) sea el correcto.
    // Se usa el cálculo oficial "módulo 11": se multiplican los números del RUT
    // de derecha a izquierda por 2, 3, 4, 5, 6, 7 (y se repite), se suman,
    // y con eso se obtiene el dígito que debería ir al final.
    private fun rutEsValido(rut: String): Boolean {
        val (numero, dv) = rut.uppercase().split("-")

        var suma = 0
        var multiplicador = 2
        for (digito in numero.reversed()) {
            suma += digito.digitToInt() * multiplicador
            multiplicador = if (multiplicador == 7) 2 else multiplicador + 1
        }

        val resultado = 11 - (suma % 11)
        val dvCorrecto = when (resultado) {
            11 -> "0"
            10 -> "K"
            else -> resultado.toString()
        }
        return dv == dvCorrecto
    }

    // Calcula cuántos años tiene una persona según su fecha de nacimiento
    private fun calcularEdad(fechaNacimiento: Long): Int {
        val nacimiento = Calendar.getInstance().apply { timeInMillis = fechaNacimiento }
        val hoy = Calendar.getInstance()

        var edad = hoy.get(Calendar.YEAR) - nacimiento.get(Calendar.YEAR)
        // Si todavía no ha llegado su cumpleaños este año, se resta uno
        val mesHoy = hoy.get(Calendar.MONTH)
        val mesNacimiento = nacimiento.get(Calendar.MONTH)
        if (mesHoy < mesNacimiento ||
            (mesHoy == mesNacimiento && hoy.get(Calendar.DAY_OF_MONTH) < nacimiento.get(Calendar.DAY_OF_MONTH))) {
            edad--
        }
        return edad
    }

    private var guardando = false

    fun finalizarRegistro(onGuardado: () -> Unit) {
        if (guardando || !validarInteres()) return
        guardando = true
        val actual = _estado.value

        viewModelScope.launch {
            val exito = try {
                repository.insertar(construirEstudiante(actual))
                true
            } catch (e: SQLiteException) {
                false
            }
            guardando = false

            if (exito) {
                _estado.update { it.copy(errores = it.errores.copy(guardado = null)) }
                onGuardado()
            } else {
                _estado.update {
                    it.copy(errores = it.errores.copy(guardado = "NO SE PUDO GUARDAR. INTENTA DE NUEVO"))
                }
            }
        }
    }

    private fun construirEstudiante(e: EstudianteUIState) = Estudiante(
        autorizo = e.autorizo,
        rut = e.rut,
        nombre = e.nombre,
        apellidos = e.apellidos,
        fechaNacimiento = requireNotNull(e.fechaNacimiento),
        genero = e.genero,
        comuna = e.comuna,
        celular = e.celular,
        email = e.email,
        actividadActual = e.actividadActual,
        otraActividad = e.otraActividad,
        establecimiento = e.establecimiento,
        comunaEstablecimiento = e.comunaEstablecimiento,
        jornada = e.jornada,
        sedes = e.sedes.toList(),
        carreras = e.carreras,
        nivelInteres = e.nivelInteres,
        afirmacion = requireNotNull(e.afirmacion)
    )
}
