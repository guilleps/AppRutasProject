package com.nuevacalifornia.rutas.domain.model

/** Estado de la sesión: decide qué grafo de navegación ve la persona (D1). */
sealed interface EstadoSesion {
    data object Cargando : EstadoSesion
    data object NoAutenticado : EstadoSesion
    data class Autenticado(val usuarioId: Long, val rol: Rol) : EstadoSesion
}

/**
 * Resultado de pedir un código de recuperación.
 * [codigoDepuracion] solo lo llena la implementación simulada (no hay correo real);
 * la implementación remota siempre devuelve `null`.
 */
data class SolicitudRecuperacion(val codigoDepuracion: String?)
