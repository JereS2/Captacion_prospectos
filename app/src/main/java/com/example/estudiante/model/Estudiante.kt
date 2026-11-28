package com.example.estudiante.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "estudiantes")
data class Estudiante(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    //Autorizacion
    val autorizo: Boolean,

    //Datos personales
    val rut : String,
    val nombre : String,
    val apellidos : String,
    val fechaNacimiento : Long,
    val genero : String,
    val comuna: String,
    val celular: String,
    val email: String,

    //Actividad actual
    val actividadActual: String,
    val otraActividad: String,
    val establecimiento: String,
    val comunaEstablecimiento: String,
    val jornada: String,

    // Intereses
    val sedes: List<String>,
    val carreras: List<String>,
    val nivelInteres: String,
    val afirmacion: Int,
    // Evento de captación (feria o colegio) activo al momento de llenar el cupón
    val eventoId: Long? = null,
    // Control para la sincronización con el servidor
    val fechaCaptura: Long = System.currentTimeMillis(),
    val estadoSync: String = ESTADO_PENDIENTE
){
    companion object {
        const val ESTADO_PENDIENTE = "PENDIENTE"
        const val ESTADO_SINCRONIZADO = "SINCRONIZADO"
        // El servidor lo rechazó por sus datos (ej: RUT ya registrado): reintentar no sirve
        const val ESTADO_RECHAZADO = "RECHAZADO"
    }
}

