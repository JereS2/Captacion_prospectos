package com.example.estudiante.util

import com.example.estudiante.model.Estudiante
import com.example.estudiante.remote.dto.ApiErrorDto
import com.example.estudiante.remote.dto.EstadoEvento
import com.example.estudiante.remote.dto.EventoDto
import com.example.estudiante.remote.dto.ProspectoDto
import com.example.estudiante.remote.dto.TipoEvento
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

/** Datos de ejemplo reutilizados por varias pruebas. */
object DatosDePrueba {

    const val ID = "6f1c2a4e-1b7d-4c1e-9a52-3d0e8b9f1a01"

    fun estudiante(
        id: String = ID,
        rut: String = "20456789-1",
        apellidos: String = "Rojas Fuentes",
        carreras: List<String> = listOf("Escuela de Informática y Telecomunicaciones|Ingeniería en Informática"),
        eventoId: Long? = 1L
    ) = Estudiante(
        id = id,
        autorizo = true,
        rut = rut,
        nombre = "Camila",
        apellidos = apellidos,
        fechaNacimiento = 1_205_496_000_000,   // 14/03/2008 a mediodía (UTC)
        genero = "Femenino",
        comuna = "Santiago",
        celular = "912345678",
        email = "camila@gmail.com",
        actividadActual = "4° Medio",
        otraActividad = "",
        establecimiento = "Instituto Nacional",
        comunaEstablecimiento = "Santiago",
        jornada = "Diurna - La V: 08.30 a 19.00 hrs",
        sedes = listOf("Alameda", "Antonio Varas"),
        carreras = carreras,
        nivelInteres = "Alto",
        afirmacion = 2,
        eventoId = eventoId,
        fechaCaptura = 1_761_000_000_000
    )

    fun prospecto(
        id: String? = ID,
        rut: String = "20456789-1",
        nombre: String = "Camila",
        carreras: List<String> = listOf("Ingeniería en Informática", "Analista Programador"),
        eventoId: Long? = 1L
    ) = ProspectoDto(
        id = id,
        rut = rut,
        nombre = nombre,
        apellidoPaterno = "Rojas",
        apellidoMaterno = "Fuentes",
        fechaNacimiento = "2008-03-14",
        genero = "Femenino",
        comuna = "Santiago",
        celular = "912345678",
        email = "camila@gmail.com",
        actividadActual = "4° Medio",
        establecimiento = "Instituto Nacional",
        comunaEstablecimiento = "Santiago",
        jornada = "Diurna - La V: 08.30 a 19.00 hrs",
        sedes = listOf("Alameda"),
        carreras = carreras,
        nivelInteres = "Alto",
        afirmacion = 2,
        eventoId = eventoId,
        fechaCaptura = "2026-10-15T14:20:00Z",
        createdAt = "2026-10-15T14:21:00Z",
        updatedAt = "2026-10-16T09:00:00Z"
    )

    fun evento(
        id: Long? = 1L,
        nombre: String = "Feria Vocacional Santiago",
        fecha: String = "2026-10-15",
        estado: EstadoEvento? = EstadoEvento.EN_CURSO
    ) = EventoDto(
        id = id,
        nombre = nombre,
        establecimiento = "Estación Mapocho",
        comuna = "Santiago",
        fecha = fecha,
        tipo = TipoEvento.FERIA,
        estado = estado
    )

    /** Simula la respuesta de error de un microservicio, tal como la lanza Retrofit. */
    fun httpError(codigo: Int, cuerpo: ApiErrorDto? = null): HttpException {
        val json = cuerpo?.let { Json.encodeToString(ApiErrorDto.serializer(), it) } ?: ""
        return HttpException(Response.error<Any>(codigo, json.toResponseBody("application/json".toMediaType())))
    }
}
