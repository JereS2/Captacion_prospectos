package com.example.estudiante.remote.dto

import kotlinx.serialization.Serializable

@Serializable
enum class TipoEvento(val etiqueta: String) {
    FERIA("Feria"),
    COLEGIO("Colegio"),
    OTRO("Otro")
}

@Serializable
enum class EstadoEvento(val etiqueta: String) {
    PLANIFICADO("Planificado"),
    EN_CURSO("En curso"),
    FINALIZADO("Finalizado")
}

// Formato JSON de ms-eventos. Al crear, id y createdAt van vacíos.
@Serializable
data class EventoDto(
    val id: Long? = null,
    val nombre: String,
    val establecimiento: String,
    val comuna: String,
    val fecha: String,                    // yyyy-MM-dd
    val tipo: TipoEvento,
    val estado: EstadoEvento? = null,
    val createdAt: String? = null
)
