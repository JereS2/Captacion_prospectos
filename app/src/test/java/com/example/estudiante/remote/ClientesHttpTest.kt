package com.example.estudiante.remote

import com.example.estudiante.data.external.ClienteFeriados
import com.example.estudiante.remote.dto.EstadoEvento
import com.example.estudiante.util.DatosDePrueba
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas de los clientes Retrofit contra un servidor HTTP local de mentira (MockWebServer):
 * revisan que las rutas y el JSON sean los que esperan los microservicios y Nager.Date.
 */
class ClientesHttpTest {

    private lateinit var servidor: MockWebServer

    @Before
    fun setUp() {
        servidor = MockWebServer().apply { start() }
    }

    @After
    fun tearDown() {
        servidor.shutdown()
    }

    private fun responder(codigo: Int, json: String = "") =
        servidor.enqueue(MockResponse().setResponseCode(codigo).setHeader("Content-Type", "application/json").setBody(json))

    @Test
    fun `listar prospectos usa la ruta y el filtro esperados e ignora campos nuevos`() = runTest {
        // Arrange: el servidor agrega un campo que la app no conoce
        val api = ClienteApi.retrofit(servidor.url("/").toString()).create(ProspectoApi::class.java)
        responder(200, """[{"id":"a","rut":"20456789-1","nombre":"Camila","apellidoPaterno":"Rojas",
            "fechaNacimiento":"2008-03-14","genero":"Femenino","comuna":"Santiago","celular":"912345678",
            "email":"c@gmail.com","actividadActual":"4° Medio","establecimiento":"INBA",
            "comunaEstablecimiento":"Santiago","jornada":"Diurna","sedes":["Alameda"],
            "carreras":["Auditoría"],"nivelInteres":"Alto","afirmacion":2,"campoNuevo":true}]""")

        // Act
        val lista = api.listar(eventoId = 2)

        // Assert
        assertEquals("/api/v1/prospectos?eventoId=2", servidor.takeRequest().path)
        assertEquals("Camila", lista.single().nombre)
    }

    @Test
    fun `sin filtro no se envia el parametro eventoId`() = runTest {
        // Arrange
        val api = ClienteApi.retrofit(servidor.url("/").toString()).create(ProspectoApi::class.java)
        responder(200, "[]")

        // Act
        api.listar(eventoId = null)

        // Assert
        assertEquals("/api/v1/prospectos", servidor.takeRequest().path)
    }

    @Test
    fun `el lote se envia como JSON sin campos nulos`() = runTest {
        // Arrange
        val api = ClienteApi.retrofit(servidor.url("/").toString()).create(ProspectoApi::class.java)
        responder(200, """{"recibidos":1,"creados":1,"actualizados":0,"rechazados":[]}""")
        val sinMaterno = DatosDePrueba.prospecto().copy(apellidoMaterno = null)

        // Act
        val resultado = api.sincronizar(listOf(sinMaterno))

        // Assert
        val peticion = servidor.takeRequest()
        val cuerpo = peticion.body.readUtf8()
        assertEquals("POST", peticion.method)
        assertEquals("/api/v1/prospectos/batch", peticion.path)
        assertTrue(cuerpo.contains("\"rut\":\"20456789-1\""))
        assertFalse(cuerpo.contains("apellidoMaterno"))
        assertEquals(1, resultado.creados)
    }

    @Test
    fun `eventos convierte los estados del servidor y el DELETE responde 204`() = runTest {
        // Arrange
        val api = ClienteApi.retrofit(servidor.url("/").toString()).create(EventoApi::class.java)
        responder(200, """[{"id":2,"nombre":"Charla","establecimiento":"Liceo","comuna":"Maipú",
            "fecha":"2026-11-28","tipo":"COLEGIO","estado":"EN_CURSO","createdAt":"2026-11-28T16:03:20Z"}]""")
        responder(204)

        // Act
        val eventos = api.listar()
        val borrado = api.eliminar(2)

        // Assert
        assertEquals(EstadoEvento.EN_CURSO, eventos.single().estado)
        assertEquals(204, borrado.code())
        servidor.takeRequest()
        assertEquals("DELETE", servidor.takeRequest().method)
    }

    @Test
    fun `cliente de feriados pide Chile del anio indicado`() = runTest {
        // Arrange: respuesta real recortada de date.nager.at
        val api = ClienteFeriados.crearApi(servidor.url("/").toString())
        responder(200, """[{"date":"2026-05-21","localName":"Día de las Glorias Navales","name":"Navy Day",
            "countryCode":"CL","fixed":false,"global":true,"counties":null,"launchYear":null,"types":["Public"]}]""")

        // Act
        val feriados = api.feriados(2026, "CL")

        // Assert
        assertEquals("/api/v3/PublicHolidays/2026/CL", servidor.takeRequest().path)
        assertEquals("Día de las Glorias Navales", feriados.single().localName)
    }

    @Test
    fun `en debug se registra el trafico HTTP en el log`() {
        // Act
        val interceptores = interceptoresDepuracion()

        // Assert: las pruebas corren sobre la variante debug
        assertEquals(1, interceptores.size)
    }
}
