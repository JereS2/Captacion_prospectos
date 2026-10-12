package com.example.estudiante.model

data class EstudianteErrores(
    //Autorización
    val autorizo: String? = null,

    //Datos personales
    val rut : String? = null,
    val nombre : String? = null,
    val apellidos : String? = null,
    val fechaNacimiento : String? = null,
    val genero : String? = null,
    val comuna : String? = null,
    val celular : String? = null,
    val email : String? = null,

    //Actividad Actual
    val actividadActual: String? = null,
    val establecimiento: String? = null,
    val comunaEstablecimiento: String? = null,
    val jornada: String? = null
)
