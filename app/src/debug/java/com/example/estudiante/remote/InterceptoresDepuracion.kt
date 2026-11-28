package com.example.estudiante.remote

import okhttp3.Interceptor
import okhttp3.logging.HttpLoggingInterceptor

// Solo en debug: muestra en Logcat cada petición y respuesta (filtrar por "okhttp").
fun interceptoresDepuracion(): List<Interceptor> =
    listOf(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
