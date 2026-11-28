package com.example.estudiante.data.external

import com.example.estudiante.remote.interceptoresDepuracion
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/** Instancia de Retrofit propia para Nager.Date (HTTPS, no necesita excepción de tráfico sin cifrar). */
object ClienteFeriados {

    const val URL_BASE = "https://date.nager.at/"

    private val json = Json { ignoreUnknownKeys = true }

    // urlBase se puede cambiar solo para las pruebas (servidor HTTP local de mentira)
    fun crearApi(urlBase: String = URL_BASE): FeriadosApi {
        val http = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            // Solo agrega el log HTTP en debug (en release la lista está vacía)
            .apply { interceptoresDepuracion().forEach(::addInterceptor) }
            .build()

        return Retrofit.Builder()
            .baseUrl(urlBase)
            .client(http)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(FeriadosApi::class.java)
    }
}
