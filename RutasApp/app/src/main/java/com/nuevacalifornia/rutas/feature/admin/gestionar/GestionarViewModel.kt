package com.nuevacalifornia.rutas.feature.admin.gestionar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

data class GestionarUiState(
    val nombreAdmin: String? = null,
    val confirmandoCierre: Boolean = false,
)

sealed interface GestionarEvento {
    data object PedirCerrarSesion : GestionarEvento
    data object ConfirmarCerrarSesion : GestionarEvento
    data object CancelarCerrarSesion : GestionarEvento
}

@HiltViewModel
class GestionarViewModel @Inject constructor(
    observarUsuarioActual: ObservarUsuarioActualUseCase,
    private val sesionRepository: SesionRepository,
) : ViewModel() {

    private val confirmando = MutableStateFlow(false)

    val estado: StateFlow<GestionarUiState> = combine(observarUsuarioActual(), confirmando) { usuario, confirmar ->
        GestionarUiState(nombreAdmin = usuario?.nombre, confirmandoCierre = confirmar)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GestionarUiState())

    fun onEvento(evento: GestionarEvento) {
        when (evento) {
            GestionarEvento.PedirCerrarSesion -> confirmando.update { true }
            GestionarEvento.CancelarCerrarSesion -> confirmando.update { false }
            GestionarEvento.ConfirmarCerrarSesion -> {
                confirmando.update { false }
                viewModelScope.launch { sesionRepository.cerrarSesion() }
            }
        }
    }
}
