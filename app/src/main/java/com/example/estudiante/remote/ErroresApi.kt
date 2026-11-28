package com.example.estudiante.remote

import com.example.estudiante.remote.dto.ApiErrorDto
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** Error de red o del servidor, con un mensaje listo para mostrar en pantalla. */
class ApiException(mensaje: String, val codigo: Int? = null) : Exception(mensaje)

object ErroresApi {
    const val SIN_CONEXION = "NO SE PUDO CONECTAR CON EL SERVIDOR. REVISA LA RED E INTENTA DE NUEVO"
    const val RUT_DUPLICADO = "ESTE RUT YA ESTÁ REGISTRADO"
    const val NO_EXISTE = "EL REGISTRO NO EXISTE O YA FUE ELIMINADO"
    const val ERROR_SERVIDOR = "ERROR EN EL SERVIDOR. INTENTA MÁS TARDE"
    const val RESPUESTA_INVALIDA = "RESPUESTA INESPERADA DEL SERVIDOR"
    const val INESPERADO = "OCURRIÓ UN ERROR INESPERADO"

    /** Convierte cualquier excepción de Retrofit/OkHttp en un mensaje en español. */
    fun mensaje(error: Throwable, mensajeConflicto: String = RUT_DUPLICADO): String = when (error) {
        is ApiException -> error.message ?: INESPERADO
        is HttpException -> when (error.code()) {
            400 -> detalleValidacion(error.response())
            404 -> NO_EXISTE
            409 -> mensajeConflicto
            in 500..599 -> ERROR_SERVIDOR
            else -> "$INESPERADO (${error.code()})"
        }
        is IOException -> SIN_CONEXION
        is SerializationException, is IllegalArgumentException -> RESPUESTA_INVALIDA
        else -> INESPERADO
    }

    // Toma el primer campo con error del cuerpo {timestamp,status,error,message,fields}
    private fun detalleValidacion(respuesta: Response<*>?): String {
        val cuerpo = runCatching { respuesta?.errorBody()?.string() }.getOrNull()
        val error = cuerpo?.let { runCatching { ClienteApi.json.decodeFromString<ApiErrorDto>(it) }.getOrNull() }
        val campo = error?.fields?.entries?.firstOrNull()
        return when {
            campo != null -> "DATOS INVÁLIDOS: ${campo.key.uppercase()} ${campo.value.uppercase()}"
            error?.message != null -> "DATOS INVÁLIDOS: ${error.message.uppercase()}"
            else -> "DATOS INVÁLIDOS"
        }
    }
}

/**
 * Ejecuta una llamada al servidor y nunca lanza excepciones (salvo la cancelación de la corrutina):
 * el error queda dentro del Result como [ApiException] con su mensaje en español.
 */
suspend fun <T> llamadaSegura(
    mensajeConflicto: String = ErroresApi.RUT_DUPLICADO,
    llamada: suspend () -> T
): Result<T> = try {
    Result.success(llamada())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(ApiException(ErroresApi.mensaje(e, mensajeConflicto), (e as? HttpException)?.code()))
}

/** Para endpoints que responden 204 sin cuerpo: un código de error se convierte en HttpException. */
fun Response<Unit>.exigirExito() {
    if (!isSuccessful) throw HttpException(this)
}
