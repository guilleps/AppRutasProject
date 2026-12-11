package com.nuevacalifornia.rutas.domain.model

import java.time.Instant

data class Comentario(
    val id: Long = 0,
    val rutaId: Long,
    val usuarioId: Long?,
    val autor: String,
    val texto: String,
    val fecha: Instant,
) {
    companion object {
        /** D5: los comentarios tienen como máximo 500 caracteres. */
        const val MAX_CARACTERES = 500
    }
}
