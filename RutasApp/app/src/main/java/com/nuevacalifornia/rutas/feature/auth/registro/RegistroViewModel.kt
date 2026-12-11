package com.nuevacalifornia.rutas.feature.auth.registro

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.core.ui.aMensaje
import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.domain.model.NuevoUsuario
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

data class RegistroUiState(
    val nombre: String = "",
    val apellido: String = "",
    val correo: String = "",
    val celular: String = "",
    val contrasena: String = "",
    val confirmacion: String = "",
    val errorNombre: UiText? = null,
    val errorApellido: UiText? = null,
    val errorCorreo: UiText? = null,
    val errorCelular: UiText? = null,
    val errorContrasena: UiText? = null,
    val errorConfirmacion: UiText? = null,
    val cargando: Boolean = false,
    val error: UiText? = null,
)

sealed interface RegistroEvento {
    data class NombreCambiado(val valor: String) : RegistroEvento
    data class ApellidoCambiado(val valor: String) : RegistroEvento
    data class CorreoCambiado(val valor: String) : RegistroEvento
    data class CelularCambiado(val valor: String) : RegistroEvento
    data class ContrasenaCambiada(val valor: String) : RegistroEvento
    data class ConfirmacionCambiada(val valor: String) : RegistroEvento
    data object Registrar : RegistroEvento
}

sealed interface RegistroEfecto {
    data class Registrado(val correo: String) : RegistroEfecto
}

/** CU Registrarse: crea una cuenta de pasajero y vuelve al login con el correo ya escrito. */
@HiltViewModel
class RegistroViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(RegistroUiState())
    val estado: StateFlow<RegistroUiState> = _estado.asStateFlow()

    private val _efectos = Channel<RegistroEfecto>(Channel.BUFFERED)
    val efectos: Flow<RegistroEfecto> = _efectos.receiveAsFlow()

    fun onEvento(evento: RegistroEvento) {
        when (evento) {
            is RegistroEvento.NombreCambiado ->
                _estado.update { it.copy(nombre = evento.valor, errorNombre = null, error = null) }
            is RegistroEvento.ApellidoCambiado ->
                _estado.update { it.copy(apellido = evento.valor, errorApellido = null, error = null) }
            is RegistroEvento.CorreoCambiado ->
                _estado.update { it.copy(correo = evento.valor.trim(), errorCorreo = null, error = null) }
            is RegistroEvento.CelularCambiado -> _estado.update {
                it.copy(celular = ValidacionCampos.soloDigitos(evento.valor, 9), errorCelular = null, error = null)
            }
            is RegistroEvento.ContrasenaCambiada ->
                _estado.update { it.copy(contrasena = evento.valor, errorContrasena = null, error = null) }
            is RegistroEvento.ConfirmacionCambiada ->
                _estado.update { it.copy(confirmacion = evento.valor, errorConfirmacion = null, error = null) }
            RegistroEvento.Registrar -> registrar()
        }
    }

    private fun registrar() {
        val s = _estado.value
        if (s.cargando) return
        val validado = s.copy(
            errorNombre = ValidacionCampos.nombre(s.nombre),
            errorApellido = ValidacionCampos.nombre(s.apellido),
            errorCorreo = ValidacionCampos.correo(s.correo),
            errorCelular = ValidacionCampos.celular(s.celular),
            errorContrasena = ValidacionCampos.contrasenaNueva(s.contrasena),
            errorConfirmacion = ValidacionCampos.confirmacion(s.contrasena, s.confirmacion),
        )
        val hayErrores = listOf(
            validado.errorNombre, validado.errorApellido, validado.errorCorreo,
            validado.errorCelular, validado.errorContrasena, validado.errorConfirmacion,
        ).any { it != null }
        if (hayErrores) {
            _estado.value = validado
            return
        }

        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            val datos = NuevoUsuario(
                nombre = s.nombre.trim(),
                apellido = s.apellido.trim(),
                correo = s.correo,
                celular = s.celular,
                contrasena = s.contrasena,
            )
            authRepository.registrar(datos)
                .onSuccess {
                    _estado.update { it.copy(cargando = false, contrasena = "", confirmacion = "") }
                    _efectos.send(RegistroEfecto.Registrado(Validaciones.normalizarCorreo(s.correo)))
                }
                .onFailure { e ->
                    _estado.update {
                        when (e) {
                            is ErrorDominio.CorreoYaRegistrado -> it.copy(cargando = false, errorCorreo = e.aMensaje())
                            is ErrorDominio.CelularYaRegistrado -> it.copy(cargando = false, errorCelular = e.aMensaje())
                            else -> it.copy(cargando = false, error = e.aMensaje())
                        }
                    }
                }
        }
    }
}
