package com.example.estudiante.repository

import com.example.estudiante.model.EstudianteDao
import com.example.estudiante.model.Estudiante

class EstudianteRepository(private val dao: EstudianteDao) {
    suspend fun obtenerEstudiantes(): List<Estudiante> = dao.obtenerEstudiantes()
    suspend fun insertar(estudiante: Estudiante) = dao.insertar(estudiante)
    suspend fun eliminar(estudiante: Estudiante) = dao.eliminar(estudiante)
}