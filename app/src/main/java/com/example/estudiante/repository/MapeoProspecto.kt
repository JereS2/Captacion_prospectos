package com.example.estudiante.repository

import com.example.estudiante.model.CatalogoCarreras
import com.example.estudiante.model.Estudiante
import com.example.estudiante.remote.dto.ProspectoDto
import com.example.estudiante.viewmodel.EstudianteUIState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// Conversión entre el formato de la app (Room y formulario) y el de ms-prospectos.
// Diferencias que se resuelven aquí:
//  - La app pide "Apellidos" en un solo campo; el servidor separa paterno y materno.
//  - La app guarda fechas en milisegundos; el servidor usa yyyy-MM-dd e ISO-8601.
//  - La app identifica cada carrera como "Escuela|Nombre"; al servidor se envía el nombre
//    visible (con "(Online)" si corresponde), que es lo que aparece en el reporte.

/** Arma la entidad Room a partir del formulario completo (ya validado). */
fun EstudianteUIState.aEstudiante(eventoId: Long?): Estudiante = Estudiante(
    autorizo = autorizo,
    rut = rut,
    nombre = nombre,
    apellidos = apellidos,
    fechaNacimiento = requireNotNull(fechaNacimiento),
    genero = genero,
    comuna = comuna,
    celular = celular,
    email = email,
    actividadActual = actividadActual,
    otraActividad = otraActividad,
    establecimiento = establecimiento,
    comunaEstablecimiento = comunaEstablecimiento,
    jornada = jornada,
    sedes = sedes.toList(),
    carreras = carreras,
    nivelInteres = nivelInteres,
    afirmacion = requireNotNull(afirmacion),
    eventoId = eventoId
)

fun Estudiante.aDto(): ProspectoDto {
    val (paterno, materno) = separarApellidos(apellidos)
    return ProspectoDto(
        id = id,
        rut = rut,
        nombre = nombre.trim(),
        apellidoPaterno = paterno,
        apellidoMaterno = materno,
        fechaNacimiento = milisAFecha(fechaNacimiento),
        genero = genero,
        comuna = comuna.trim(),
        celular = celular,
        email = email,
        actividadActual = actividadActual,
        otraActividad = otraActividad.trim().ifEmpty { null },
        establecimiento = establecimiento.trim(),
        comunaEstablecimiento = comunaEstablecimiento.trim(),
        jornada = jornada,
        sedes = sedes,
        carreras = carreras.map(::carreraANombre),
        nivelInteres = nivelInteres,
        afirmacion = afirmacion,
        eventoId = eventoId,
        fechaCaptura = Instant.ofEpochMilli(fechaCaptura).toString()
    )
}

/** Carga un prospecto del servidor en el formulario, para editarlo con las mismas validaciones. */
fun ProspectoDto.aFormulario(): EstudianteUIState = EstudianteUIState(
    autorizo = true,
    rut = rut,
    nombre = nombre,
    apellidos = listOfNotNull(apellidoPaterno, apellidoMaterno).joinToString(" "),
    fechaNacimiento = fechaAMilis(fechaNacimiento),
    genero = genero,
    comuna = comuna,
    celular = celular,
    email = email,
    actividadActual = actividadActual,
    otraActividad = otraActividad.orEmpty(),
    establecimiento = establecimiento,
    comunaEstablecimiento = comunaEstablecimiento,
    jornada = jornada,
    sedes = sedes.toSet(),
    carreras = carreras.map(::nombreACarreraId),
    nivelInteres = nivelInteres,
    afirmacion = afirmacion
)

/** Datos editados listos para el PUT: conserva id, evento y fecha de captura originales. */
fun EstudianteUIState.aDto(original: ProspectoDto): ProspectoDto =
    aEstudiante(original.eventoId)
        .copy(id = requireNotNull(original.id))
        .aDto()
        .copy(fechaCaptura = original.fechaCaptura)

// "Pérez Soto" -> ("Pérez", "Soto"); "Silva" -> ("Silva", null); "De la Fuente Rojas" -> ("De", "la Fuente Rojas")
internal fun separarApellidos(apellidos: String): Pair<String, String?> {
    val partes = apellidos.trim().split(Regex("\\s+"), limit = 2)
    return partes[0] to partes.getOrNull(1)
}

// El selector de fecha guarda la fecha local del teléfono; se usa la misma zona para no correr el día
fun Long.aFechaLocal(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

// Mediodía: así ningún cambio de zona horaria mueve la fecha al día anterior o siguiente
fun LocalDate.aMilis(): Long = atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

internal fun milisAFecha(milis: Long): String = milis.aFechaLocal().toString()

internal fun fechaAMilis(fecha: String): Long = LocalDate.parse(fecha).aMilis()

private val carrerasPorEtiqueta = CatalogoCarreras.todas.associateBy { it.etiqueta }

internal fun carreraANombre(id: String): String =
    CatalogoCarreras.porId[id]?.etiqueta ?: id.substringAfter('|')

// Si el servidor tiene una carrera que no está en el catálogo, se conserva tal cual
internal fun nombreACarreraId(nombre: String): String =
    carrerasPorEtiqueta[nombre]?.id ?: nombre
