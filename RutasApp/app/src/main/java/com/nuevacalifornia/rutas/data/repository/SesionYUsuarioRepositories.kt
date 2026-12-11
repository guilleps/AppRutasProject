package com.nuevacalifornia.rutas.data.repository

import com.nuevacalifornia.rutas.data.local.dao.UsuarioDao
import com.nuevacalifornia.rutas.data.mapper.aDominio
import com.nuevacalifornia.rutas.data.sesion.AlmacenSesion
import com.nuevacalifornia.rutas.domain.model.EstadoSesion
import com.nuevacalifornia.rutas.domain.model.Usuario
import com.nuevacalifornia.rutas.domain.repository.SesionRepository
import com.nuevacalifornia.rutas.domain.repository.UsuarioRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Singleton
class DefaultSesionRepository @Inject constructor(
    private val almacen: AlmacenSesion,
) : SesionRepository {
    override val estado: Flow<EstadoSesion> = almacen.estado.distinctUntilChanged()

    override suspend fun cerrarSesion() = almacen.limpiar()
}

@Singleton
class DefaultUsuarioRepository @Inject constructor(
    private val dao: UsuarioDao,
) : UsuarioRepository {
    override fun observarUsuario(id: Long): Flow<Usuario?> = dao.observar(id).map { it?.aDominio() }
}
