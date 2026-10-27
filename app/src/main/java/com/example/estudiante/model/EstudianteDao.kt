package com.example.estudiante.model

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface EstudianteDao {
    @Query("SELECT * FROM estudiantes ORDER BY fechaCaptura DESC")
    suspend fun obtenerEstudiantes(): List<Estudiante>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(estudiante: Estudiante)

    @Delete
    suspend fun eliminar(estudiante: Estudiante)
}