package com.example.estudiante.model

// Afirmaciones de "¿Con cuál te sientes más identificado?" tal como aparecen en el cupón.
// En el estado se guarda solo el número (1 a 4), que corresponde a la posición + 1 en esta lista.
object CatalogoAfirmaciones {
    val textos: List<String> = listOf(
        "Estudiar es una inversión para aumentar mis ingresos y progresar en la vida, tanto yo como mi familia.",
        "Estudiar es seguir mi vocación para encontrar mi lugar en el mundo laboral. Los ingresos que recibiré no son lo central.",
        "Estudiar es una nueva oportunidad para retomar esa carrera que dejé pendiente, postergué, o de darme la posibilidad de comenzar otra nueva carrera.",
        "Estudiar es muy importante, sin embargo, no sé si tendré los ingresos suficientes para financiar mi carrera."
    )
}