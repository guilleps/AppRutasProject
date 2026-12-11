package com.nuevacalifornia.rutas.domain.model

import java.time.LocalTime

/** Horario de una ruta (D9: una ruta tiene a lo sumo un horario). */
data class Horario(
    val id: Long = 0,
    val rutaId: Long,
    val horaPrimerBus: LocalTime,
    val horaUltimoBus: LocalTime,
    val frecuenciaMinutos: Int,
) {
    init {
        require(frecuenciaMinutos > 0) { "La frecuencia debe ser mayor a 0" }
    }

    /**
     * Indica si la ruta opera a la [hora] dada (D12).
     * Soporta horarios que cruzan la medianoche (por ejemplo 05:00–01:00).
     */
    fun enServicio(hora: LocalTime): Boolean =
        if (!horaUltimoBus.isBefore(horaPrimerBus)) {
            !hora.isBefore(horaPrimerBus) && !hora.isAfter(horaUltimoBus)
        } else {
            !hora.isBefore(horaPrimerBus) || !hora.isAfter(horaUltimoBus)
        }
}
