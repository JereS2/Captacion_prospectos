package com.example.estudiante.remote

import com.example.estudiante.remote.dto.EventoDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

// Endpoints de ms-eventos (puerto 8082)
interface EventoApi {

    @GET("api/v1/eventos")
    suspend fun listar(): List<EventoDto>

    @GET("api/v1/eventos/{id}")
    suspend fun obtener(@Path("id") id: Long): EventoDto

    @POST("api/v1/eventos")
    suspend fun crear(@Body evento: EventoDto): EventoDto

    @PUT("api/v1/eventos/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body evento: EventoDto): EventoDto

    @DELETE("api/v1/eventos/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}
