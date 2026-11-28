package com.example.estudiante.repository

import com.example.estudiante.remote.EventoApi
import com.example.estudiante.remote.dto.EventoDto
import com.example.estudiante.remote.exigirExito
import com.example.estudiante.remote.llamadaSegura

/** CRUD de eventos contra ms-eventos. Igual que en prospectos, los errores vuelven dentro del Result. */
class EventoRepository(private val api: EventoApi) {

    suspend fun listar(): Result<List<EventoDto>> =
        llamadaSegura(CONFLICTO) { api.listar() }

    suspend fun obtener(id: Long): Result<EventoDto> =
        llamadaSegura(CONFLICTO) { api.obtener(id) }

    suspend fun crear(evento: EventoDto): Result<EventoDto> =
        llamadaSegura(CONFLICTO) { api.crear(evento) }

    suspend fun actualizar(id: Long, evento: EventoDto): Result<EventoDto> =
        llamadaSegura(CONFLICTO) { api.actualizar(id, evento) }

    suspend fun eliminar(id: Long): Result<Unit> =
        llamadaSegura(CONFLICTO) { api.eliminar(id).exigirExito() }

    private companion object {
        const val CONFLICTO = "EL EVENTO ENTRA EN CONFLICTO CON DATOS EXISTENTES"
    }
}
