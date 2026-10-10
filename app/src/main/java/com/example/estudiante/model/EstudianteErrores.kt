package com.example.estudiante.model

data class EstudianteErrores(
    val rut : String? = null,
    val nombre : String? = null,
    val apellidos : String? = null,
    val fechaNacimiento : String? = null, //Mejor un tipo Date?
    val genero : String? = null,
    val comuna : String? = null,
    val celular : String? = null,
    val email : String? = null
)
