package com.example.estudiante.remote

import okhttp3.Interceptor

// En release no se registra el tráfico HTTP (contiene datos personales de los prospectos).
fun interceptoresDepuracion(): List<Interceptor> = emptyList()
