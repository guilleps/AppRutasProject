package com.nuevacalifornia.rutas.testutil

import com.nuevacalifornia.rutas.data.local.dao.UsuarioDao
import com.nuevacalifornia.rutas.data.local.entity.UsuarioEntity
import com.nuevacalifornia.rutas.data.seed.CargaInicial
import com.nuevacalifornia.rutas.data.sesion.AlmacenSesion
import com.nuevacalifornia.rutas.domain.model.EstadoSesion
import com.nuevacalifornia.rutas.domain.model.NuevoUsuario
import com.nuevacalifornia.rutas.domain.model.Rol
import com.nuevacalifornia.rutas.domain.model.SolicitudRecuperacion
import com.nuevacalifornia.rutas.domain.model.Usuario
import com.nuevacalifornia.rutas.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

val USUARIO_PRUEBA = Usuario(1, "María", "López", "maria@demo.pe", "900000002", Rol.PASAJERO)

/** AuthRepository configurable: cada operación devuelve el resultado que el test indique. */
class FakeAuthRepository : AuthRepository {
    var resultadoLogin: Result<Usuario> = Result.success(USUARIO_PRUEBA)
    var resultadoRegistro: Result<Usuario> = Result.success(USUARIO_PRUEBA)
    var resultadoSolicitud: Result<SolicitudRecuperacion> = Result.success(SolicitudRecuperacion("123456"))
    var resultadoValidacion: Result<Unit> = Result.success(Unit)
    var resultadoRestablecer: Result<Unit> = Result.success(Unit)

    val llamadasLogin = mutableListOf<Pair<String, String>>()
    val registros = mutableListOf<NuevoUsuario>()

    override suspend fun iniciarSesion(correo: String, contrasena: String): Result<Usuario> {
        llamadasLogin += correo to contrasena
        return resultadoLogin
    }

    override suspend fun registrar(datos: NuevoUsuario): Result<Usuario> {
        registros += datos
        return resultadoRegistro
    }

    override suspend fun solicitarRecuperacion(correo: String) = resultadoSolicitud
    override suspend fun validarCodigo(correo: String, codigo: String) = resultadoValidacion
    override suspend fun restablecerContrasena(correo: String, codigo: String, nuevaContrasena: String) =
        resultadoRestablecer
}

/** DAO en memoria con las mismas reglas de unicidad que la tabla real. */
class FakeUsuarioDao : UsuarioDao {
    private val filas = MutableStateFlow<Map<Long, UsuarioEntity>>(emptyMap())
    private var siguienteId = 1L

    override suspend fun insertar(usuario: UsuarioEntity): Long {
        val actuales = filas.value.values
        check(actuales.none { it.correo == usuario.correo }) { "UNIQUE correo" }
        check(actuales.none { it.celular == usuario.celular }) { "UNIQUE celular" }
        val id = siguienteId++
        filas.value = filas.value + (id to usuario.copy(id = id))
        return id
    }

    override suspend fun buscarPorCorreo(correo: String) = filas.value.values.firstOrNull { it.correo == correo }
    override suspend fun contarPorCelular(celular: String) = filas.value.values.count { it.celular == celular }
    override fun observar(id: Long): Flow<UsuarioEntity?> = filas.map { it[id] }
    override suspend fun actualizarHash(id: Long, hash: String) {
        val fila = filas.value[id] ?: return
        filas.value = filas.value + (id to fila.copy(hashContrasena = hash))
    }
    override suspend fun contar() = filas.value.size
}

class FakeAlmacenSesion : AlmacenSesion {
    val tokens = mutableListOf<String>()
    private val _estado = MutableStateFlow<EstadoSesion>(EstadoSesion.NoAutenticado)
    override val estado: Flow<EstadoSesion> = _estado

    override suspend fun guardar(usuarioId: Long, rol: Rol, token: String) {
        tokens += token
        _estado.value = EstadoSesion.Autenticado(usuarioId, rol)
    }

    override suspend fun limpiar() {
        _estado.value = EstadoSesion.NoAutenticado
    }

    val estadoActual: EstadoSesion get() = _estado.value
}

class FakeCargaInicial : CargaInicial {
    var llamadas = 0
    override suspend fun asegurarCargado() {
        llamadas++
    }
}
