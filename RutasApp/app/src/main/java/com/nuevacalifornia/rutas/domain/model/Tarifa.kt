package com.nuevacalifornia.rutas.domain.model

enum class TipoTarifa { GENERAL, UNIVERSITARIO, ESCOLAR, ADULTO_MAYOR }

/**
 * Tarifa de una ruta (D11: cada ruta tiene su tarifario; un tipo no se repite en la misma ruta).
 * El precio se guarda en céntimos para evitar errores de redondeo de `Double`.
 */
data class Tarifa(
    val id: Long = 0,
    val rutaId: Long,
    val tipo: TipoTarifa,
    val precioCentimos: Int,
    val descripcion: String,
    val restriccion: String? = null,
) {
    init {
        require(precioCentimos > 0) { "El precio debe ser mayor a 0" }
    }
}
