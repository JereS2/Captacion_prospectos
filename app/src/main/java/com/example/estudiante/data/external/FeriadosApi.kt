package com.example.estudiante.data.external

import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path

// API pública externa Nager.Date (https://date.nager.at), sin clave.
// Es independiente de los microservicios propios: otra URL, otro cliente y otro repositorio.
interface FeriadosApi {

    @GET("api/v3/PublicHolidays/{anio}/{pais}")
    suspend fun feriados(@Path("anio") anio: Int, @Path("pais") pais: String): List<FeriadoDto>
}

/** Un feriado tal como lo entrega Nager.Date. Solo se declaran los campos que usa la app. */
@Serializable
data class FeriadoDto(
    val date: String,                  // yyyy-MM-dd
    val localName: String,             // nombre en español, ej: "Día de las Glorias Navales"
    val global: Boolean = true,        // false = feriado regional
    val counties: List<String>? = null // regiones donde aplica, ej: ["CL-AP"]
)
