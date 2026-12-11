package com.nuevacalifornia.rutas.data.repository

import kotlin.coroutines.cancellation.CancellationException

/**
 * Como `runCatching`, pero sin capturar `CancellationException`: si la corrutina se cancela,
 * la cancelación debe propagarse y no convertirse en un `Result.failure`.
 */
internal inline fun <T> resultado(bloque: () -> T): Result<T> =
    try {
        Result.success(bloque())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
