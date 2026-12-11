package com.nuevacalifornia.rutas.domain.model

/**
 * Punto geográfico en grados decimales (WGS84).
 * Tipo propio del dominio: la capa de dominio no depende de Google Maps (`LatLng`).
 */
data class Coordenada(val latitud: Double, val longitud: Double) {
    init {
        require(latitud in -90.0..90.0) { "Latitud fuera de rango: $latitud" }
        require(longitud in -180.0..180.0) { "Longitud fuera de rango: $longitud" }
    }
}
