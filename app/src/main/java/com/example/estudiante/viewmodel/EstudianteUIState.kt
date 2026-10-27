package com.example.estudiante.viewmodel

data class EstudianteUIState(
    //Autorización
    val autorizo : Boolean = false,

    //Datos personales
    val rut : String = "",
    val nombre : String = "",
    val apellidos : String = "",
    val fechaNacimiento : Long? = null,
    val genero : String = "",
    val comuna : String = "",
    val celular : String = "",
    val email : String = "",

    // Actividad Actual
    val actividadActual : String = "", //"4° Medio, Egresado Enseñanza Media, Otra
    val otraActividad : String = "",
    val establecimiento : String = "",
    val comunaEstablecimiento : String = "",
    val jornada : String = "", //Diurna, Vespertina

    //Sedes de interés
    val sedes : Set<String> = emptySet(),

    //Carreras de interés
    val carreras : List<String> = emptyList(),

    //Nivel de interés
    val nivelInteres : String = "",     // Alto, Medio, Bajo
    val afirmacion : Int? = null,       // 1 a 4

    val errores : EstudianteErrores = EstudianteErrores()
)
