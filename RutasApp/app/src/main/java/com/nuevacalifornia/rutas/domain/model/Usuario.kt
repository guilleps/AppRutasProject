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

    /**
     * Nombre que ven los demás en los comentarios: nombre e inicial del apellido ("María L."),
     * para no exponer el nombre completo de una persona en un espacio público.
     */
    val nombrePublico: String get() = nombrePublico(nombre, apellido)

    companion object {
        fun nombrePublico(nombre: String, apellido: String): String =
            listOfNotNull(nombre.trim(), apellido.trim().firstOrNull()?.let { "${it.uppercaseChar()}." })
                .filter { it.isNotEmpty() }
                .joinToString(" ")
    }
}

/** Datos que el pasajero puede cambiar en Modificar cuenta. El correo no: es su identificador de acceso. */
data class DatosPerfil(
    val nombre: String,
    val apellido: String,
    val celular: String,
)

/** Datos que ingresa una persona al crear su cuenta. Siempre se registra como pasajero. */
data class NuevoUsuario(
    val nombre: String,
    val apellido: String,
    val correo: String,
    val celular: String,
    val contrasena: String,
)
