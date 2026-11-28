package com.example.estudiante.model

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EstudianteDao {
    @Query("SELECT * FROM estudiantes ORDER BY fechaCaptura DESC")
    suspend fun obtenerEstudiantes(): List<Estudiante>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(estudiante: Estudiante)

    @Delete
    suspend fun eliminar(estudiante: Estudiante)

    // ---------- Sincronización con ms-prospectos ----------

    @Query("SELECT * FROM estudiantes WHERE estadoSync = :estado ORDER BY fechaCaptura")
    suspend fun obtenerPorEstado(estado: String): List<Estudiante>

    @Query("UPDATE estudiantes SET estadoSync = :estado WHERE id IN (:ids)")
    suspend fun actualizarEstado(ids: List<String>, estado: String)

    // Se actualiza solo cuando cambia la tabla, para mostrar el contador en pantalla
    @Query("SELECT COUNT(*) FROM estudiantes WHERE estadoSync = :estado")
    fun contarPorEstado(estado: String): Flow<Int>
}
