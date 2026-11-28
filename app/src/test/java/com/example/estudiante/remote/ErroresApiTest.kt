package com.example.estudiante.remote

import com.example.estudiante.remote.dto.ApiErrorDto
import com.example.estudiante.util.DatosDePrueba
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

class ErroresApiTest {

    @Test
    fun `400 con campos muestra el primer campo con error`() {
        // Arrange
        val error = DatosDePrueba.httpError(
            400, ApiErrorDto(400, "Bad Request", "Hay campos con errores", mapOf("rut" to "dígito verificador incorrecto"))
        )

        // Act
        val mensaje = ErroresApi.mensaje(error)

        // Assert
        assertEquals("DATOS INVÁLIDOS: RUT DÍGITO VERIFICADOR INCORRECTO", mensaje)
    }

    @Test
    fun `400 sin campos usa el mensaje del servidor`() {
        // Arrange
        val error = DatosDePrueba.httpError(400, ApiErrorDto(400, message = "El lote no puede estar vacío"))

        // Act + Assert
        assertEquals("DATOS INVÁLIDOS: EL LOTE NO PUEDE ESTAR VACÍO", ErroresApi.mensaje(error))
    }

    @Test
    fun `400 sin cuerpo legible muestra datos invalidos`() {
        // Arrange
        val error = HttpException(Response.error<Any>(400, "<html>no es json</html>".toResponseBody()))

        // Act + Assert
        assertEquals("DATOS INVÁLIDOS", ErroresApi.mensaje(error))
    }

    @Test
    fun `404, 409, 5xx y otros codigos tienen su propio mensaje`() {
        // Act + Assert
        assertEquals(ErroresApi.NO_EXISTE, ErroresApi.mensaje(DatosDePrueba.httpError(404)))
        assertEquals("ESTE RUT YA ESTÁ REGISTRADO", ErroresApi.mensaje(DatosDePrueba.httpError(409)))
        assertEquals(ErroresApi.ERROR_SERVIDOR, ErroresApi.mensaje(DatosDePrueba.httpError(503)))
        assertEquals("${ErroresApi.INESPERADO} (418)", ErroresApi.mensaje(DatosDePrueba.httpError(418)))
    }

    @Test
    fun `409 puede tener otro mensaje cuando no se trata de RUT`() {
        // Act
        val mensaje = ErroresApi.mensaje(DatosDePrueba.httpError(409), mensajeConflicto = "EL EVENTO YA EXISTE")

        // Assert
        assertEquals("EL EVENTO YA EXISTE", mensaje)
    }

    @Test
    fun `sin conexion o timeout se informa como problema de red`() {
        // Act + Assert
        assertEquals(ErroresApi.SIN_CONEXION, ErroresApi.mensaje(IOException()))
        assertEquals(ErroresApi.SIN_CONEXION, ErroresApi.mensaje(SocketTimeoutException()))
    }

    @Test
    fun `JSON inesperado y errores desconocidos tienen mensaje generico`() {
        // Act + Assert
        assertEquals(ErroresApi.RESPUESTA_INVALIDA, ErroresApi.mensaje(SerializationException("campo faltante")))
        assertEquals(ErroresApi.INESPERADO, ErroresApi.mensaje(IllegalStateException()))
        assertEquals("YA TRADUCIDO", ErroresApi.mensaje(ApiException("YA TRADUCIDO")))
    }

    @Test
    fun `llamadaSegura devuelve el valor cuando la llamada funciona`() = runTest {
        // Act
        val resultado = llamadaSegura { 42 }

        // Assert
        assertEquals(42, resultado.getOrThrow())
    }

    @Test
    fun `llamadaSegura convierte el error en ApiException con su codigo`() = runTest {
        // Act
        val resultado = llamadaSegura { throw DatosDePrueba.httpError(404) }

        // Assert
        val error = resultado.exceptionOrNull() as ApiException
        assertEquals(ErroresApi.NO_EXISTE, error.message)
        assertEquals(404, error.codigo)
    }

    @Test(expected = CancellationException::class)
    fun `llamadaSegura no oculta la cancelacion de la corrutina`() = runTest {
        // Act: si la pantalla se cierra, la corrutina se cancela y eso no debe tratarse como error de red
        llamadaSegura { throw CancellationException("pantalla cerrada") }
    }

    @Test
    fun `exigirExito acepta 204 y rechaza un codigo de error`() {
        // Arrange
        val ok = Response.success(204, Unit)
        val error = Response.error<Unit>(500, "".toResponseBody())

        // Act
        ok.exigirExito()
        val lanzada = runCatching { error.exigirExito() }.exceptionOrNull()

        // Assert
        assertTrue(lanzada is HttpException)
        assertEquals(500, (lanzada as HttpException).code())
    }
}
