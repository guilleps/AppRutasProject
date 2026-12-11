package com.nuevacalifornia.rutas.core.ui.formulario

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.core.ui.aMensaje
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Base de las listas "Gestionar X": maneja el flujo Eliminar → confirmar/cancelar → mensaje
 * de eliminación exitosa (o el error), igual en todos los CU.
 *
 * @param T el elemento que se va a eliminar (con los datos que necesite el diálogo).
 */
abstract class ListaGestionViewModel<T : Any> : ViewModel() {

    private val _aEliminar = MutableStateFlow<T?>(null)

    /** Elemento con el diálogo de confirmación abierto, o `null`. */
    protected val aEliminar: StateFlow<T?> = _aEliminar.asStateFlow()

    private val _mensajes = Channel<UiText>(Channel.BUFFERED)
    val mensajes: Flow<UiText> = _mensajes.receiveAsFlow()

    protected abstract suspend fun eliminar(elemento: T): Result<Unit>

    fun pedirEliminar(elemento: T) {
        _aEliminar.value = elemento
    }

    fun cancelarEliminar() {
        _aEliminar.value = null
    }

    fun confirmarEliminar() {
        val elemento = _aEliminar.value ?: return
        _aEliminar.value = null
        viewModelScope.launch {
            eliminar(elemento)
                .onSuccess { _mensajes.send(UiText.de(R.string.form_eliminacion_exitosa)) }
                .onFailure { _mensajes.send(it.aMensaje()) }
        }
    }
}
