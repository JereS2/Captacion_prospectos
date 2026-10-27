package com.example.estudiante.viewmodel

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
    val jornada: String? = null,

    //Sedes de interés
    val sedes: String? = null,

    //Carreras de interés
    val carreras: String? = null,

    //Nivel de interés y afirmación
    val nivelInteres: String? = null,
    val afirmacion: String? = null,

    //Guardado
    val guardado: String? = null
)
