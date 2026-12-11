package com.nuevacalifornia.rutas.data.seed

/**
 * Garantiza que la base local tenga sus datos iniciales antes de usarla.
 * Los repositorios dependen de esta interfaz (no de [SeedLoader]) para poder probarse sin Android.
 */
interface CargaInicial {
    suspend fun asegurarCargado()
}
