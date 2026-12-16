package com.nuevacalifornia.rutas.data.repository

import androidx.room3.withWriteTransaction
import com.nuevacalifornia.rutas.data.archivos.AlmacenFotosPerfil
import com.nuevacalifornia.rutas.data.local.RutasDatabase
import com.nuevacalifornia.rutas.data.local.dao.UsuarioDao
import com.nuevacalifornia.rutas.data.mapper.aDominio
import com.nuevacalifornia.rutas.data.sesion.AlmacenSesion
import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.domain.model.DatosPerfil
import com.nuevacalifornia.rutas.domain.model.EstadoSesion
import com.nuevacalifornia.rutas.domain.model.Usuario
import com.nuevacalifornia.rutas.domain.repository.SesionRepository
import com.nuevacalifornia.rutas.domain.repository.UsuarioRepository
import com.nuevacalifornia.rutas.domain.validacion.Validaciones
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
    private val db: RutasDatabase,
    private val dao: UsuarioDao,
    private val fotos: AlmacenFotosPerfil,
) : UsuarioRepository {
    override fun observarUsuario(id: Long): Flow<Usuario?> = dao.observar(id).map { it?.aDominio() }

    override suspend fun actualizarPerfil(id: Long, datos: DatosPerfil): Result<Unit> = resultado {
        val celular = datos.celular.trim()
        // La UI ya valida; se repite aquí porque el origen de datos nunca confía en el cliente.
        require(Validaciones.esNombreValido(datos.nombre)) { "Nombre inválido" }
        require(Validaciones.esNombreValido(datos.apellido)) { "Apellido inválido" }
        require(Validaciones.esCelularValido(celular)) { "Celular inválido" }
        db.withWriteTransaction {
            if (dao.contarPorCelularExcepto(celular, id) > 0) throw ErrorDominio.CelularYaRegistrado()
            if (dao.actualizarDatos(id, datos.nombre.trim(), datos.apellido.trim(), celular) == 0) {
                throw ErrorDominio.NoEncontrado()
            }
        }
    }

    override suspend fun actualizarFoto(id: Long, origen: String?): Result<Unit> = resultado {
        val anterior = dao.fotoDe(id)
        val nueva = origen?.let { fotos.guardar(id, it) }
        if (dao.actualizarFoto(id, nueva) == 0) {
            fotos.eliminar(nueva)
            throw ErrorDominio.NoEncontrado()
        }
        // La foto anterior se borra solo cuando la nueva ya quedó registrada.
        fotos.eliminar(anterior)
    }
}
