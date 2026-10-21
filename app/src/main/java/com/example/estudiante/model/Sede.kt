
package com.example.estudiante.model

/** Una sede del cupón. `nombre` es lo que se guarda; `detalle` es la comuna que el cupón muestra entre paréntesis. */
data class Sede(
    val nombre: String,
    val detalle: String? = null
) {
    val etiqueta: String
        get() = if (detalle == null) nombre else "$nombre ($detalle)"
}

object CatalogoSedes {

    // linkedMapOf mantiene el orden de las regiones tal como aparecen en el cupón.
    val porRegion: Map<String, List<Sede>> = linkedMapOf(
        "Región Metropolitana" to listOf(
            Sede("Alameda", "Santiago Centro"),
            Sede("Antonio Varas", "Providencia"),
            Sede("Maipú"),
            Sede("Melipilla"),
            Sede("Padre Alonso de Ovalle", "Santiago Centro"),
            Sede("Plaza Norte", "Huechuraba"),
            Sede("Plaza Oeste", "Cerrillos"),
            Sede("Plaza Vespucio", "La Florida"),
            Sede("Puente Alto"),
            Sede("San Bernardo"),
            Sede("San Carlos de Apoquindo", "Las Condes"),
            Sede("San Joaquín")
        ),
        "Región de Valparaíso" to listOf(
            Sede("Valparaíso"),
            Sede("Viña del Mar")
        ),
        "Región del Biobío" to listOf(
            Sede("Concepción"),
            Sede("Campus Arauco"),
            Sede("Campus Nacimiento")
        ),
        "Región de la Araucanía" to listOf(
            Sede("Campus Villarrica")
        ),
        "Región de los Lagos" to listOf(
            Sede("Puerto Montt")
        )
    )
}
