package com.example.estudiante.model

import androidx.room.TypeConverter
import org.json.JSONArray

class Converters {
    @TypeConverter
    fun listaATexto(lista: List<String>): String = JSONArray(lista).toString()

    @TypeConverter
    fun textoALista(texto: String): List<String> {
        val arreglo = JSONArray(texto)
        return List(arreglo.length()) { indice -> arreglo.getString(indice) }
    }
}