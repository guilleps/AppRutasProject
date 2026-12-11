package com.nuevacalifornia.rutas.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nuevacalifornia.rutas.core.designsystem.componentes.PantallaCargando
import com.nuevacalifornia.rutas.domain.model.EstadoSesion
import com.nuevacalifornia.rutas.domain.model.Rol
import com.nuevacalifornia.rutas.domain.repository.SesionRepository
import com.nuevacalifornia.rutas.feature.admin.AdminShell
import com.nuevacalifornia.rutas.feature.auth.AuthFlow
import com.nuevacalifornia.rutas.feature.pasajero.PasajeroShell
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class AppViewModel @Inject constructor(
    sesionRepository: SesionRepository,
) : ViewModel() {
    val estado: StateFlow<EstadoSesion> = sesionRepository.estado
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoSesion.Cargando)
}

/**
 * Raíz de navegación (plan §2.4). Elige el grafo según la sesión:
 * sin sesión → autenticación; pasajero → pestañas del pasajero; administrador → gestión.
 * Cada grafo tiene su propia pila, así que al cerrar sesión no queda historial del rol anterior.
 */
@Composable
fun AppRoot(viewModel: AppViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    when (val sesion = estado) {
        EstadoSesion.Cargando -> PantallaCargando()
        EstadoSesion.NoAutenticado -> AlcanceViewModels(clave = "auth") { AuthFlow() }
        is EstadoSesion.Autenticado -> {
            // Un alcance por usuario y rol: al cambiar de sesión se descarta todo el estado anterior.
            val clave = "${sesion.rol.name}-${sesion.usuarioId}"
            key(clave) {
                AlcanceViewModels(clave = clave) {
                    when (sesion.rol) {
                        Rol.PASAJERO -> PasajeroShell()
                        Rol.ADMINISTRADOR -> AdminShell()
                    }
                }
            }
        }
    }
}
