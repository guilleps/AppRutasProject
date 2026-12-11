package com.nuevacalifornia.rutas.feature.pasajero.ajustes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nuevacalifornia.rutas.domain.model.Usuario
import com.nuevacalifornia.rutas.domain.repository.SesionRepository
import com.nuevacalifornia.rutas.domain.usecase.ObservarUsuarioActualUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AjustesUiState(
    val usuario: Usuario? = null,
    val confirmandoCierre: Boolean = false,
)

sealed interface AjustesEvento {
    data object PedirCerrarSesion : AjustesEvento
    data object ConfirmarCerrarSesion : AjustesEvento
    data object CancelarCerrarSesion : AjustesEvento
}

/** F3.5 (parcial): datos de la cuenta y cerrar sesión. */
@HiltViewModel
class AjustesViewModel @Inject constructor(
    observarUsuarioActual: ObservarUsuarioActualUseCase,
    private val sesionRepository: SesionRepository,
) : ViewModel() {

    private val confirmando = MutableStateFlow(false)

    val estado: StateFlow<AjustesUiState> = combine(observarUsuarioActual(), confirmando) { usuario, confirmar ->
        AjustesUiState(usuario = usuario, confirmandoCierre = confirmar)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AjustesUiState())

    fun onEvento(evento: AjustesEvento) {
        when (evento) {
            AjustesEvento.PedirCerrarSesion -> confirmando.update { true }
            AjustesEvento.CancelarCerrarSesion -> confirmando.update { false }
            AjustesEvento.ConfirmarCerrarSesion -> {
                confirmando.update { false }
                // AppRoot reacciona al cambio de sesión y muestra el login.
                viewModelScope.launch { sesionRepository.cerrarSesion() }
            }
        }
    }
}
