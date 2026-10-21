package com.example.estudiante.model

data class Carrera(
    val nombre: String,
    val escuela: String,
    val tipo: String          // CatalogoCarreras.PROFESIONALES o CatalogoCarreras.TECNICAS
) {
    val id: String get() = "$escuela|$nombre"

    val etiqueta: String
        get() = if (escuela == CatalogoCarreras.ONLINE) "$nombre (Online)" else nombre
}

object CatalogoCarreras {

    const val ONLINE = "Duoc Online"
    const val MAXIMO = 3

    const val PROFESIONALES = "Carreras profesionales"
    const val TECNICAS = "Carreras técnica nivel superior"

    private fun escuela(
        nombre: String,
        profesionales: List<String>,
        tecnicas: List<String>
    ): Pair<String, List<Carrera>> = nombre to (
            profesionales.map { Carrera(it, nombre, PROFESIONALES) } +
                    tecnicas.map { Carrera(it, nombre, TECNICAS) }
            )

    // Orden alfabético de escuelas, con Duoc Online al final.
    val porEscuela: Map<String, List<Carrera>> = linkedMapOf(

        escuela(
            "Escuela de Administración y Negocios",
            profesionales = listOf(
                "Auditoría",
                "Ingeniería en Administración Mención Finanzas",
                "Ingeniería en Administración Mención Gestión de Personas",
                "Ingeniería en Administración Mención Innovación y Emprendimiento",
                "Ingeniería en Comercio Exterior",
                "Ingeniería en Gestión Logística",
                "Ingeniería en Marketing Digital"
            ),
            tecnicas = listOf(
                "Comercio Exterior",
                "Contabilidad General Mención Legislación Tributaria",
                "Técnico en Administración",
                "Técnico en Gestión Logística"
            )
        ),

        escuela(
            "Escuela de Comunicación",
            profesionales = listOf(
                "Animación Digital",
                "Comunicación Audiovisual",
                "Ingeniería en Sonido",
                "Publicidad",
                "Relaciones Públicas y Comunicación Organizacional"
            ),
            tecnicas = listOf(
                "Técnico Audiovisual",
                "Tecnología en Sonido e Iluminación"
            )
        ),

        escuela(
            "Escuela de Construcción",
            profesionales = listOf(
                "Ingeniería en Construcción",
                "Ingeniería en Prevención de Riesgos"
            ),
            tecnicas = listOf(
                "Dibujo y Modelamiento Arquitectónico y Estructural",
                "Restauración de Bienes Patrimoniales",
                "Técnico en Construcción",
                "Técnico en Prevención de Riesgos",
                "Técnico Topógrafo Geomático"
            )
        ),

        escuela(
            "Escuela de Diseño",
            profesionales = listOf(
                "Diseño de Ambientes",
                "Diseño de Vestuario",
                "Diseño Gráfico",
                "Diseño Industrial e Innovación en Productos",
                "Ilustración para Contextos Globales"
            ),
            tecnicas = listOf(
                "Desarrollo y Diseño Web"
            )
        ),

        escuela(
            "Escuela de Gastronomía",
            profesionales = listOf(
                "Gastronomía Internacional"
            ),
            tecnicas = listOf(
                "Gastronomía"
            )
        ),

        escuela(
            "Escuela de Informática y Telecomunicaciones",
            profesionales = listOf(
                "Ingeniería en Informática",
                "Ingeniería en Infraestructura Tecnológica",
                "Ingeniería en Redes y Telecomunicaciones"
            ),
            tecnicas = listOf(
                "Analista Programador",
                "Técnico en Redes y Telecomunicaciones"
            )
        ),

        escuela(
            "Escuela de Ingeniería y Recursos Naturales",
            profesionales = listOf(
                "Ingeniería Agrícola",
                "Ingeniería en Electricidad y Automatización Industrial",
                "Ingeniería en Mantenimiento Industrial",
                "Ingeniería en Maquinaria y Vehículos Pesados",
                "Ingeniería en Mecánica Automotriz y Autotrónica",
                "Ingeniería en Medio Ambiente"
            ),
            tecnicas = listOf(
                "Técnico Agrícola",
                "Técnico en Calidad de Alimentos",
                "Técnico en Electricidad y Automatización Industrial",
                "Técnico en Electricidad y Energías Renovables",
                "Técnico en Geología",
                "Técnico en Mantenimiento Industrial",
                "Técnico en Maquinaria y Vehículos Pesados",
                "Técnico en Mecánica Automotriz y Autotrónica",
                "Técnico en Operación y Supervisión de Procesos Mineros",
                "Técnico Veterinario y Pecuario"
            )
        ),

        escuela(
            "Escuela de Salud y Bienestar",
            profesionales = listOf(
                "Informática Biomédica"
            ),
            tecnicas = listOf(
                "Preparador Físico",
                "Técnico de Enfermería",
                "Técnico de Laboratorio Clínico y Banco de Sangre",
                "Técnico de Radiodiagnóstico y Radioterapia",
                "Técnico en Odontología",
                "Técnico en Química y Farmacia"
            )
        ),

        escuela(
            "Escuela de Turismo y Hospitalidad",
            // En el cupón, "Administración en Turismo y Hospitalidad" no tiene casilla propia:
            // se marca una de sus cuatro menciones.
            profesionales = listOf(
                "Administración en Turismo y Hospitalidad, Mención Administración Hotelera",
                "Administración en Turismo y Hospitalidad, Mención Ecoturismo",
                "Administración en Turismo y Hospitalidad, Mención Gestión de Destinos Turísticos",
                "Administración en Turismo y Hospitalidad, Mención Hospitality Management"
            ),
            tecnicas = listOf(
                "Técnico en Turismo y Hospitalidad"
            )
        ),

        escuela(
            ONLINE,
            profesionales = listOf(
                "Administración Pública",
                "Ingeniería en Marketing Digital",
                "Auditoría y Análisis de Negocios",
                "Ingeniería en Gestión de Personas",
                "Relaciones Públicas y Comunicación Organizacional",
                "Ingeniería en Prevención de Riesgos",
                "Ingeniería en Ciberseguridad",
                "Ingeniería en Ciencia de Datos",
                "Ingeniería en Automatización y Control Industrial",
                "Ingeniería Industrial"
            ),
            tecnicas = listOf(
                "Administración de Empresas",
                "Contabilidad Tributaria",
                "Técnico en Operaciones Logísticas",
                "Técnico en Prevención de Riesgos Laborales",
                "Desarrollo y Diseño Web",
                "Analista Programador Computacional",
                "Desarrollo de Aplicaciones",
                "Técnico en Control y Monitoreo Remoto de Procesos Mineros",
                "Técnico en Trabajo Social"
            )
        )
    )

    val todas: List<Carrera> = porEscuela.values.flatten()

    /** Para pasar de un id guardado en el estado a la carrera completa. */
    val porId: Map<String, Carrera> = todas.associateBy { it.id }
}