package com.nuevacalifornia.rutas.data.seed

import kotlinx.serialization.Serializable

/* Formato de los archivos JSON de `assets/seed/`. Las coordenadas van como [latitud, longitud]. */

@Serializable
data class RutaSeed(
    val id: Long,
    val letra: String,
    val nombre: String,
    val color: String,
    val ida: List<List<Double>>,
    /** Si no se indica, la vuelta es el recorrido de ida al revés. */
    val vuelta: List<List<Double>>? = null,
)

@Serializable
data class HorarioSeed(val rutaId: Long, val primerBus: String, val ultimoBus: String, val frecuenciaMin: Int)

@Serializable
data class TarifaSeed(
    val rutaId: Long,
    val tipo: String,
    val precioCentimos: Int,
    val descripcion: String,
    val restriccion: String? = null,
)

@Serializable
data class ChoferSeed(
    val id: Long,
    val nombre: String,
    val apellido: String,
    val dni: String,
    val licencia: String,
    val categoria: String,
)

@Serializable
data class UnidadSeed(val numero: String, val placa: String, val capacidad: Int, val rutaId: Long?, val choferId: Long?)

@Serializable
data class UsuarioSeed(
    val nombre: String,
    val apellido: String,
    val correo: String,
    val celular: String,
    val rol: String,
    val contrasena: String,
)

@Serializable
data class ComentarioSeed(val rutaId: Long, val correoAutor: String, val texto: String, val haceMinutos: Long)
