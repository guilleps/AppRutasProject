package com.nuevacalifornia.rutas.core.ui

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Mensajes breves (Snackbar) que sobreviven a la navegación: un formulario muestra
 * "Guardado exitoso" y vuelve a la lista, y el mensaje se ve en la lista.
 * Se crea una vez por grafo de navegación y se entrega con [LocalAvisos].
 */
@Stable
class Avisos internal constructor(
    val host: SnackbarHostState,
    private val scope: CoroutineScope?,
    private val context: Context?,
) {
    fun mostrar(texto: UiText) {
        val ctx = context ?: return
        val scope = scope ?: return
        scope.launch {
            host.currentSnackbarData?.dismiss()
            host.showSnackbar(texto.asString(ctx))
        }
    }
}

/** Valor por defecto (previews y tests): no muestra nada. */
val LocalAvisos = staticCompositionLocalOf { Avisos(SnackbarHostState(), scope = null, context = null) }

@Composable
fun rememberAvisos(): Avisos {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    return remember(scope, context) { Avisos(SnackbarHostState(), scope, context) }
}
