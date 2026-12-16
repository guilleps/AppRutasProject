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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado común de los formularios Agregar/Modificar (plan §2.4: una pantalla para ambos).
 *
 * @param F datos editables del formulario (data class con los valores tal como los escribe la persona).
 * @param C enum con los campos que pueden mostrar un error.
 */
data class FormularioUiState<F, C>(
    val datos: F,
    val original: F,
    val esEdicion: Boolean,
    val cargando: Boolean,
    val errores: Map<C, UiText> = emptyMap(),
    val guardando: Boolean = false,
    val error: UiText? = null,
) {
    val hayCambios: Boolean get() = datos != original
    fun errorDe(campo: C): UiText? = errores[campo]
}

sealed interface FormularioEfecto {
    data class Guardado(val mensaje: UiText) : FormularioEfecto
    data object NoEncontrado : FormularioEfecto
}

/**
 * Base de los formularios del administrador. Resuelve lo que todos repiten:
 * cargar el registro en modo edición, "Vaciar todo" / "Restaurar todo", validar antes de
 * guardar, evitar doble envío, y llevar los errores de dominio al campo que corresponde.
 *
 * Las subclases deben llamar a [iniciar] al final de su bloque `init` (no se hace aquí porque
 * en el constructor de la base las propiedades de la subclase todavía no existen).
 */
abstract class FormularioViewModel<F, C>(
    private val id: Long?,
    private val vacio: F,
) : ViewModel() {

    private val _estado = MutableStateFlow(
        FormularioUiState<F, C>(datos = vacio, original = vacio, esEdicion = id != null, cargando = id != null),
    )
    val estado: StateFlow<FormularioUiState<F, C>> = _estado.asStateFlow()

    private val _efectos = Channel<FormularioEfecto>(Channel.BUFFERED)
    val efectos: Flow<FormularioEfecto> = _efectos.receiveAsFlow()

    /** Lee el registro a editar; `null` si ya no existe. */
    protected abstract suspend fun cargar(id: Long): F?

    /** Devuelve los errores por campo; vacío si los datos son válidos. */
    protected abstract fun validar(datos: F): Map<C, UiText>

    /** Guarda los datos ya validados. [id] es `null` al crear. */
    protected abstract suspend fun persistir(id: Long?, datos: F): Result<Long>

    /** Campo al que pertenece un error de dominio (por ejemplo, una placa repetida). */
    protected open fun campoDeError(error: Throwable): C? = null

    /** Mensaje al guardar; cada CU puede usar el suyo (por ejemplo, "Comentario publicado"). */
    protected open fun mensajeExito(esEdicion: Boolean): UiText =
        UiText.de(if (esEdicion) R.string.form_modificacion_exitosa else R.string.form_guardado_exitoso)

    protected fun iniciar() {
        val id = id ?: return
        viewModelScope.launch {
            val datos = runCatching { cargar(id) }.getOrNull()
            if (datos == null) {
                _efectos.send(FormularioEfecto.NoEncontrado)
            } else {
                _estado.update { it.copy(datos = datos, original = datos, cargando = false) }
            }
        }
    }

    /** Cambia los datos y borra el error de los campos tocados. */
    protected fun editar(vararg campos: C, cambio: (F) -> F) {
        _estado.update { s ->
            s.copy(datos = cambio(s.datos), errores = s.errores - campos.toSet(), error = null)
        }
    }

    /** "Vaciar todo" al crear, "Restaurar todo" al editar (flujos alternos de los CU). */
    fun reiniciar() {
        _estado.update { s ->
            s.copy(datos = if (s.esEdicion) s.original else vacio, errores = emptyMap(), error = null)
        }
    }

    fun guardar() {
        val s = _estado.value
        if (s.cargando || s.guardando) return
        val errores = validar(s.datos)
        if (errores.isNotEmpty()) {
            _estado.update { it.copy(errores = errores, error = UiText.de(R.string.form_revisar_campos)) }
            return
        }
        _estado.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            persistir(id, s.datos)
                .onSuccess {
                    _estado.update { it.copy(guardando = false, original = it.datos) }
                    _efectos.send(FormularioEfecto.Guardado(mensajeExito(s.esEdicion)))
                }
                .onFailure { e ->
                    val campo = campoDeError(e)
                    _estado.update {
                        if (campo != null) {
                            it.copy(guardando = false, errores = it.errores + (campo to e.aMensaje()))
                        } else {
                            it.copy(guardando = false, error = e.aMensaje())
                        }
                    }
                }
        }
    }
}
