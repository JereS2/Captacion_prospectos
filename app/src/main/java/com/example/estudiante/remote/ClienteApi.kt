package com.example.estudiante.remote

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object ClienteApi {

    // ignoreUnknownKeys: si el backend agrega campos, la app no se cae.
    // explicitNulls = false: los campos nulos no se envían (el backend los toma como vacíos).
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    // Tiempos cortos: en modo kiosco es preferible fallar rápido y dejar el cupón PENDIENTE
    // a tener al siguiente interesado esperando.
    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .apply { interceptoresDepuracion().forEach(::addInterceptor) }
            .build()
    }

    fun retrofit(baseUrl: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(http)
            .addConverterFactory(json.asConverterFactory("application/json; charset=UTF-8".toMediaType()))
            .build()
}
