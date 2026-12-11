package com.nuevacalifornia.rutas.domain.model

enum class Sentido { IDA, VUELTA }

/**
 * Ruta de la empresa, identificada por su letra (única).
 * Los recorridos son listas ordenadas de puntos marcados por el administrador (D13).
 */
data class Ruta(
    val id: Long = 0,
    val letra: String,
    val nombre: String,
    val colorHex: String,
    val recorridoIda: List<Coordenada> = emptyList(),
    val recorridoVuelta: List<Coordenada> = emptyList(),
) {
    fun recorrido(sentido: Sentido): List<Coordenada> = when (sentido) {
        Sentido.IDA -> recorridoIda
        Sentido.VUELTA -> recorridoVuelta
    }
}
