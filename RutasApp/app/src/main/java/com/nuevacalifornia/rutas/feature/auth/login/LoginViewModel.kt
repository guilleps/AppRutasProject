package com.nuevacalifornia.rutas.feature.auth.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.core.ui.aMensaje
import com.nuevacalifornia.rutas.domain.repository.AuthRepository
import com.nuevacalifornia.rutas.feature.auth.ValidacionCampos
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val correo: String = "",
    val contrasena: String = "",
    val errorCorreo: UiText? = null,
    val errorContrasena: UiText? = null,
    val cargando: Boolean = false,
    val error: UiText? = null,
)

sealed interface LoginEvento {
    data class CorreoCambiado(val valor: String) : LoginEvento
    data class ContrasenaCambiada(val valor: String) : LoginEvento
    data object Entrar : LoginEvento
}

/**
 * CU Loguearse. Al iniciar sesión con éxito no navega: la sesión cambia y `AppRoot`
 * muestra el grafo del rol correspondiente.
 */
@HiltViewModel(assistedFactory = LoginViewModel.Factory::class)
class LoginViewModel @AssistedInject constructor(
    @Assisted correoInicial: String?,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _estado = MutableStateFlow(LoginUiState(correo = correoInicial.orEmpty()))
    val estado: StateFlow<LoginUiState> = _estado.asStateFlow()

    fun onEvento(evento: LoginEvento) {
        when (evento) {
            is LoginEvento.CorreoCambiado ->
                _estado.update { it.copy(correo = evento.valor.trim(), errorCorreo = null, error = null) }
            is LoginEvento.ContrasenaCambiada ->
                _estado.update { it.copy(contrasena = evento.valor, errorContrasena = null, error = null) }
            LoginEvento.Entrar -> entrar()
        }
    }

    private fun entrar() {
        val actual = _estado.value
        if (actual.cargando) return
        val errorCorreo = ValidacionCampos.correo(actual.correo)
        val errorContrasena = ValidacionCampos.requerido(actual.contrasena)
        if (errorCorreo != null || errorContrasena != null) {
            _estado.update { it.copy(errorCorreo = errorCorreo, errorContrasena = errorContrasena) }
            return
        }
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            authRepository.iniciarSesion(actual.correo, actual.contrasena)
                .onSuccess { _estado.update { it.copy(cargando = false, contrasena = "") } }
                .onFailure { e -> _estado.update { it.copy(cargando = false, error = e.aMensaje()) } }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(correoInicial: String?): LoginViewModel
    }
}
