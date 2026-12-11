package com.nuevacalifornia.rutas.feature.auth.recuperar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuevacalifornia.rutas.BuildConfig
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.core.ui.aMensaje
import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.domain.repository.AuthRepository
import com.nuevacalifornia.rutas.domain.validacion.Validaciones
import com.nuevacalifornia.rutas.feature.auth.ValidacionCampos
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PasoRecuperacion { CORREO, CODIGO, CONTRASENA }

data class RecuperarUiState(
    val paso: PasoRecuperacion = PasoRecuperacion.CORREO,
    val correo: String = "",
    val codigo: String = "",
    val contrasena: String = "",
    val confirmacion: String = "",
    val errorCorreo: UiText? = null,
    val errorCodigo: UiText? = null,
    val errorContrasena: UiText? = null,
    val errorConfirmacion: UiText? = null,
    /** Solo en debug y modo simulado: no hay servidor que envíe el correo. */
    val codigoDepuracion: String? = null,
    val cargando: Boolean = false,
    val error: UiText? = null,
)

sealed interface RecuperarEvento {
    data class CorreoCambiado(val valor: String) : RecuperarEvento
    data class CodigoCambiado(val valor: String) : RecuperarEvento
    data class ContrasenaCambiada(val valor: String) : RecuperarEvento
    data class ConfirmacionCambiada(val valor: String) : RecuperarEvento
    data object EnviarCodigo : RecuperarEvento
    data object ValidarCodigo : RecuperarEvento
    data object Guardar : RecuperarEvento

    /** Atrás dentro del flujo; en el primer paso sale de la pantalla. */
    data object PasoAnterior : RecuperarEvento
}

sealed interface RecuperarEfecto {
    data class Restablecida(val correo: String) : RecuperarEfecto
    data object Salir : RecuperarEfecto
}

/**
 * CU Recuperar contraseña, en 3 pasos: correo → código → nueva contraseña.
 *
 * Diferencia consciente con el documento: el sistema responde igual exista o no el correo
 * (no dice "el correo no está registrado"), para que nadie pueda averiguar qué correos tienen cuenta.
 */
@HiltViewModel
class RecuperarViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(RecuperarUiState())
    val estado: StateFlow<RecuperarUiState> = _estado.asStateFlow()

    private val _efectos = Channel<RecuperarEfecto>(Channel.BUFFERED)
    val efectos: Flow<RecuperarEfecto> = _efectos.receiveAsFlow()

    fun onEvento(evento: RecuperarEvento) {
        when (evento) {
            is RecuperarEvento.CorreoCambiado ->
                _estado.update { it.copy(correo = evento.valor.trim(), errorCorreo = null, error = null) }
            is RecuperarEvento.CodigoCambiado -> _estado.update {
                it.copy(codigo = ValidacionCampos.soloDigitos(evento.valor, 6), errorCodigo = null, error = null)
            }
            is RecuperarEvento.ContrasenaCambiada ->
                _estado.update { it.copy(contrasena = evento.valor, errorContrasena = null, error = null) }
            is RecuperarEvento.ConfirmacionCambiada ->
                _estado.update { it.copy(confirmacion = evento.valor, errorConfirmacion = null, error = null) }
            RecuperarEvento.EnviarCodigo -> enviarCodigo()
            RecuperarEvento.ValidarCodigo -> validarCodigo()
            RecuperarEvento.Guardar -> guardar()
            RecuperarEvento.PasoAnterior -> pasoAnterior()
        }
    }

    private fun enviarCodigo() {
        val s = _estado.value
        if (s.cargando) return
        val errorCorreo = ValidacionCampos.correo(s.correo)
        if (errorCorreo != null) {
            _estado.update { it.copy(errorCorreo = errorCorreo) }
            return
        }
        ejecutar {
            authRepository.solicitarRecuperacion(s.correo)
                .onSuccess { solicitud ->
                    _estado.update {
                        it.copy(
                            paso = PasoRecuperacion.CODIGO,
                            codigo = "",
                            codigoDepuracion = solicitud.codigoDepuracion.takeIf { BuildConfig.DEBUG },
                            cargando = false,
                        )
                    }
                }
                .onFailure(::mostrarError)
        }
    }

    private fun validarCodigo() {
        val s = _estado.value
        if (s.cargando) return
        val errorCodigo = ValidacionCampos.codigo(s.codigo)
        if (errorCodigo != null) {
            _estado.update { it.copy(errorCodigo = errorCodigo) }
            return
        }
        ejecutar {
            authRepository.validarCodigo(s.correo, s.codigo)
                .onSuccess { _estado.update { it.copy(paso = PasoRecuperacion.CONTRASENA, cargando = false) } }
                .onFailure(::mostrarError)
        }
    }

    private fun guardar() {
        val s = _estado.value
        if (s.cargando) return
        val errorContrasena = ValidacionCampos.contrasenaNueva(s.contrasena)
        val errorConfirmacion = ValidacionCampos.confirmacion(s.contrasena, s.confirmacion)
        if (errorContrasena != null || errorConfirmacion != null) {
            _estado.update { it.copy(errorContrasena = errorContrasena, errorConfirmacion = errorConfirmacion) }
            return
        }
        ejecutar {
            authRepository.restablecerContrasena(s.correo, s.codigo, s.contrasena)
                .onSuccess {
                    _estado.update { it.copy(cargando = false, contrasena = "", confirmacion = "") }
                    _efectos.send(RecuperarEfecto.Restablecida(Validaciones.normalizarCorreo(s.correo)))
                }
                .onFailure { e ->
                    // Si el código venció o ya no sirve, hay que pedir otro desde el paso 1.
                    if (e is ErrorDominio.CodigoExpirado || e is ErrorDominio.CodigoInvalido) {
                        _estado.update {
                            it.copy(paso = PasoRecuperacion.CORREO, codigo = "", codigoDepuracion = null)
                        }
                    }
                    mostrarError(e)
                }
        }
    }

    private fun pasoAnterior() {
        val s = _estado.value
        if (s.cargando) return
        when (s.paso) {
            PasoRecuperacion.CORREO -> viewModelScope.launch { _efectos.send(RecuperarEfecto.Salir) }
            PasoRecuperacion.CODIGO -> _estado.update {
                it.copy(paso = PasoRecuperacion.CORREO, codigo = "", codigoDepuracion = null, error = null)
            }
            PasoRecuperacion.CONTRASENA -> _estado.update {
                it.copy(paso = PasoRecuperacion.CODIGO, contrasena = "", confirmacion = "", error = null)
            }
        }
    }

    private fun ejecutar(accion: suspend () -> Unit) {
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch { accion() }
    }

    private fun mostrarError(e: Throwable) {
        _estado.update { it.copy(cargando = false, error = e.aMensaje()) }
    }
}
