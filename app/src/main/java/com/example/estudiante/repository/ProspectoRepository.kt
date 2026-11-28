package com.example.estudiante.repository

import com.example.estudiante.model.Estudiante
import com.example.estudiante.model.EstudianteDao
import com.example.estudiante.remote.ErroresApi
import com.example.estudiante.remote.ProspectoApi
import com.example.estudiante.remote.dto.CarreraReporteDto
import com.example.estudiante.remote.dto.ProspectoDto
import com.example.estudiante.remote.dto.RechazoDto
import com.example.estudiante.remote.exigirExito
import com.example.estudiante.remote.llamadaSegura
import kotlinx.coroutines.flow.Flow

/** Resumen de un envío al servidor. [rechazados] trae un mensaje listo para mostrar por cada cupón rechazado. */
data class ResultadoSincronizacion(
    val enviados: Int,
    val sincronizados: Int,
    val rechazados: List<String>
)

/**
 * Prospectos: Room es la fuente principal (el kiosco funciona sin red) y ms-prospectos
 * recibe los cupones cuando hay conexión. Las funciones remotas nunca lanzan excepciones:
 * devuelven un Result con el mensaje de error en español.
 */
class ProspectoRepository(
    private val dao: EstudianteDao,
    private val api: ProspectoApi
) {
    // ---------- Local ----------

    suspend fun obtenerEstudiantes(): List<Estudiante> = dao.obtenerEstudiantes()
    suspend fun insertar(estudiante: Estudiante) = dao.insertar(estudiante)
    suspend fun eliminar(estudiante: Estudiante) = dao.eliminar(estudiante)

    fun contarPendientes(): Flow<Int> = dao.contarPorEstado(Estudiante.ESTADO_PENDIENTE)

    // ---------- Sincronización ----------

    /** Envía un cupón recién guardado. Si no hay red, queda PENDIENTE para el próximo intento. */
    suspend fun sincronizar(estudiante: Estudiante): Result<ResultadoSincronizacion> =
        enviarLote(listOf(estudiante))

    /** "Sincronizar pendientes": envía todo lo PENDIENTE a POST /batch, en lotes de [MAXIMO_LOTE]. */
    suspend fun sincronizarPendientes(): Result<ResultadoSincronizacion> {
        val pendientes = dao.obtenerPorEstado(Estudiante.ESTADO_PENDIENTE)
        var total = ResultadoSincronizacion(0, 0, emptyList())
        for (lote in pendientes.chunked(MAXIMO_LOTE)) {
            val resultado = enviarLote(lote).getOrElse { return Result.failure(it) }
            total = ResultadoSincronizacion(
                enviados = total.enviados + resultado.enviados,
                sincronizados = total.sincronizados + resultado.sincronizados,
                rechazados = total.rechazados + resultado.rechazados
            )
        }
        return Result.success(total)
    }

    // El endpoint es idempotente por id, así que reenviar un cupón ya recibido no lo duplica.
    // Lo aceptado queda SINCRONIZADO y lo rechazado por sus datos, RECHAZADO (reintentar no lo arreglaría).
    // Si falla la conexión no se toca nada: todo sigue PENDIENTE.
    private suspend fun enviarLote(lote: List<Estudiante>): Result<ResultadoSincronizacion> =
        llamadaSegura { api.sincronizar(lote.map { it.aDto() }) }.map { respuesta ->
            val idsRechazados = respuesta.rechazados
                .mapNotNull { it.id ?: lote.getOrNull(it.indice)?.id }
                .toSet()
            val idsAceptados = lote.map { it.id }.filterNot { it in idsRechazados }

            if (idsAceptados.isNotEmpty()) dao.actualizarEstado(idsAceptados, Estudiante.ESTADO_SINCRONIZADO)
            if (idsRechazados.isNotEmpty()) dao.actualizarEstado(idsRechazados.toList(), Estudiante.ESTADO_RECHAZADO)

            ResultadoSincronizacion(
                enviados = lote.size,
                sincronizados = idsAceptados.size,
                rechazados = respuesta.rechazados.map(::describirRechazo)
            )
        }

    private fun describirRechazo(rechazo: RechazoDto): String {
        val motivo = if (rechazo.motivo.contains("RUT", ignoreCase = true) && rechazo.motivo.contains("existe"))
            ErroresApi.RUT_DUPLICADO
        else
            rechazo.motivo.uppercase()
        return rechazo.rut?.let { "$it: $motivo" } ?: motivo
    }

    // ---------- Administración (directo contra el servidor) ----------

    suspend fun listarRemotos(eventoId: Long?): Result<List<ProspectoDto>> =
        llamadaSegura { api.listar(eventoId) }

    suspend fun obtenerRemoto(id: String): Result<ProspectoDto> =
        llamadaSegura { api.obtener(id) }

    suspend fun actualizarRemoto(id: String, prospecto: ProspectoDto): Result<ProspectoDto> =
        llamadaSegura { api.actualizar(id, prospecto) }

    suspend fun eliminarRemoto(id: String): Result<Unit> =
        llamadaSegura { api.eliminar(id).exigirExito() }

    suspend fun reporteCarreras(eventoId: Long?): Result<List<CarreraReporteDto>> =
        llamadaSegura { api.reporteCarreras(eventoId) }

    companion object {
        // Límite que acepta POST /batch en ms-prospectos
        const val MAXIMO_LOTE = 500
    }
}
