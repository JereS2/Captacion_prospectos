package com.example.estudiante.model

data class EstudianteUIState(
    val autorizo : Boolean = false, //Ley 21.719
    val rut : String = "",
    val nombre : String = "",
    val apellidos : String = "",
    val fechaNacimiento : String = "", //Mejor un tipo Date?
    val genero : String = "",
    val comuna : String = "",
    val celular : String = "",
    val email : String = "",
    val errores : EstudianteErrores = EstudianteErrores()
)
