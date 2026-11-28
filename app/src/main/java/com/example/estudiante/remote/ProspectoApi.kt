package com.example.estudiante.remote

import com.example.estudiante.remote.dto.BatchResultadoDto
import com.example.estudiante.remote.dto.CarreraReporteDto
import com.example.estudiante.remote.dto.ProspectoDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

// Endpoints de ms-prospectos (puerto 8081). Un @Query nulo no se envía.
interface ProspectoApi {

    @GET("api/v1/prospectos")
    suspend fun listar(@Query("eventoId") eventoId: Long? = null): List<ProspectoDto>

    @GET("api/v1/prospectos/{id}")
    suspend fun obtener(@Path("id") id: String): ProspectoDto

    @POST("api/v1/prospectos")
    suspend fun crear(@Body prospecto: ProspectoDto): ProspectoDto

    @PUT("api/v1/prospectos/{id}")
    suspend fun actualizar(@Path("id") id: String, @Body prospecto: ProspectoDto): ProspectoDto

    // Responde 204 sin cuerpo, por eso se pide la Response completa
    @DELETE("api/v1/prospectos/{id}")
    suspend fun eliminar(@Path("id") id: String): Response<Unit>

    // Sincronización masiva, idempotente por id
    @POST("api/v1/prospectos/batch")
    suspend fun sincronizar(@Body lote: List<ProspectoDto>): BatchResultadoDto

    @GET("api/v1/prospectos/reportes/carreras")
    suspend fun reporteCarreras(@Query("eventoId") eventoId: Long? = null): List<CarreraReporteDto>
}
