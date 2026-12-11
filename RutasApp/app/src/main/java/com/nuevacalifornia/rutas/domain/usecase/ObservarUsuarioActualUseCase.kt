package com.nuevacalifornia.rutas.domain.usecase

import com.nuevacalifornia.rutas.domain.model.EstadoSesion
import com.nuevacalifornia.rutas.domain.model.Usuario
import com.nuevacalifornia.rutas.domain.repository.SesionRepository
import com.nuevacalifornia.rutas.domain.repository.UsuarioRepository
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/** Usuario de la sesión actual, o `null` si no hay sesión. Se actualiza si cambian sus datos. */
class ObservarUsuarioActualUseCase @Inject constructor(
    private val sesionRepository: SesionRepository,
    private val usuarioRepository: UsuarioRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<Usuario?> = sesionRepository.estado.flatMapLatest { sesion ->
        when (sesion) {
            is EstadoSesion.Autenticado -> usuarioRepository.observarUsuario(sesion.usuarioId)
            else -> flowOf(null)
        }
    }
}
