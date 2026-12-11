package com.nuevacalifornia.rutas.domain.model

enum class Rol { PASAJERO, ADMINISTRADOR }

data class Usuario(
    val id: Long,
    val nombre: String,
    val apellido: String,
    val correo: String,
    val celular: String,
    val rol: Rol,
    val fotoUri: String? = null,
) {
    val nombreCompleto: String get() = "$nombre $apellido"
}

/** Datos que ingresa una persona al crear su cuenta. Siempre se registra como pasajero. */
data class NuevoUsuario(
    val nombre: String,
    val apellido: String,
    val correo: String,
    val celular: String,
    val contrasena: String,
)
