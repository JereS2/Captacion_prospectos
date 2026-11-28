package com.example.estudiante.data.external

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Feriado ya convertido al formato de la app. */
data class Feriado(
    val fecha: LocalDate,
    val nombre: String,
    val nacional: Boolean
)

/**
 * Feriados de Chile desde Nager.Date. Cada año se pide una sola vez por sesión:
 * el resultado queda en memoria y lo comparten la pantalla de feriados y el formulario de eventos.
 */
class FeriadosRepository(
    private val api: FeriadosApi,
    private val pais: String = PAIS_CHILE
) {
    private val cache = mutableMapOf<Int, List<Feriado>>()
    private val mutex = Mutex()

    /** [forzar] = true ignora la caché (al deslizar para actualizar). */
    suspend fun feriados(anio: Int, forzar: Boolean = false): Result<List<Feriado>> {
        if (!forzar) cache[anio]?.let { return Result.success(it) }
        // El Mutex evita pedir el mismo año dos veces si la pantalla y el formulario cargan a la vez
        return mutex.withLock {
            if (!forzar) cache[anio]?.let { return@withLock Result.success(it) }
            try {
                val feriados = api.feriados(anio, pais)
                    .map { Feriado(LocalDate.parse(it.date), it.localName, it.global) }
                    .sortedBy { it.fecha }
                cache[anio] = feriados
                Result.success(feriados)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(IllegalStateException(mensajeError(e), e))
            }
        }
    }

    /** El feriado de esa fecha, o null si no lo es o si no se pudo consultar (es solo un aviso). */
    suspend fun feriadoEn(fecha: LocalDate): Feriado? =
        feriados(fecha.year).getOrNull()?.firstOrNull { it.fecha == fecha }

    private fun mensajeError(e: Exception): String = when (e) {
        is IOException -> "NO SE PUDO CONECTAR CON EL SERVICIO DE FERIADOS. REVISA LA CONEXIÓN A INTERNET"
        is HttpException -> "EL SERVICIO DE FERIADOS NO ESTÁ DISPONIBLE (${e.code()})"
        is SerializationException, is IllegalArgumentException, is DateTimeParseException ->
            "RESPUESTA INESPERADA DEL SERVICIO DE FERIADOS"
        else -> "NO SE PUDIERON CARGAR LOS FERIADOS"
    }

    companion object {
        const val PAIS_CHILE = "CL"
    }
}
