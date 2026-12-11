package com.nuevacalifornia.rutas.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Recolecta efectos de un solo uso (navegar, mostrar un aviso) solo mientras la pantalla
 * está visible. `Dispatchers.Main.immediate` evita perder un efecto entre recomposiciones.
 */
@Composable
fun <T> RecolectarEfectos(efectos: Flow<T>, onEfecto: (T) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val accion by rememberUpdatedState(onEfecto)
    LaunchedEffect(efectos, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            withContext(Dispatchers.Main.immediate) {
                efectos.collect { accion(it) }
            }
        }
    }
}
