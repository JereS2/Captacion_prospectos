package com.example.estudiante.remote.dto

import kotlinx.serialization.Serializable

// Formato JSON de ms-prospectos. El mismo objeto sirve para enviar y recibir:
// al enviar, el servidor ignora createdAt/updatedAt.
@Serializable
data class ProspectoDto(
    val id: String? = null,
    val rut: String,
    val nombre: String,
    val apellidoPaterno: String,
    val apellidoMaterno: String? = null,
    val fechaNacimiento: String,          // yyyy-MM-dd
    val genero: String,
    val comuna: String,
    val celular: String,
    val email: String,
    val actividadActual: String,
    val otraActividad: String? = null,
    val establecimiento: String,
    val comunaEstablecimiento: String,
    val jornada: String,
    val sedes: List<String>,
    val carreras: List<String>,           // en orden de prioridad
    val nivelInteres: String,
    val afirmacion: Int,
    val eventoId: Long? = null,
    val fechaCaptura: String? = null,     // ISO-8601, ej: 2026-11-28T14:00:00Z
    val createdAt: String? = null,
    val updatedAt: String? = null
)

@Serializable
data class BatchResultadoDto(
    val recibidos: Int,
    val creados: Int,
    val actualizados: Int,
    val rechazados: List<RechazoDto> = emptyList()
)

@Serializable
data class RechazoDto(
    val indice: Int,
    val id: String? = null,
    val rut: String? = null,
    val motivo: String
)

@Serializable
data class CarreraReporteDto(
    val carrera: String,
    val total: Long,
    val primeraOpcion: Long
)

// Cuerpo de error común a ambos microservicios
@Serializable
data class ApiErrorDto(
    val status: Int? = null,
    val error: String? = null,
    val message: String? = null,
    val fields: Map<String, String>? = null
)
