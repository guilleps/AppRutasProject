package com.nuevacalifornia.rutas.domain.model

data class Chofer(
    val id: Long = 0,
    val nombre: String,
    val apellido: String,
    val dni: String,
    val numeroLicencia: String,
    val categoriaLicencia: String,
) {
    val nombreCompleto: String get() = "$nombre $apellido"
}

/**
 * Unidad (bus) de la empresa. D10: un chofer maneja a lo sumo una unidad.
 * [rutaId] y [choferId] pueden ser nulos cuando la unidad queda liberada.
 */
data class Unidad(
    val id: Long = 0,
    val numero: String,
    val placa: String,
    val capacidad: Int,
    val rutaId: Long?,
    val choferId: Long?,
) {
    init {
        require(capacidad > 0) { "La capacidad debe ser mayor a 0" }
    }
}
