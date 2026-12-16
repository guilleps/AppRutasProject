package com.nuevacalifornia.rutas.testutil

import com.nuevacalifornia.rutas.data.local.dao.UsuarioDao
import com.nuevacalifornia.rutas.data.local.entity.UsuarioEntity
import com.nuevacalifornia.rutas.data.seed.CargaInicial
import com.nuevacalifornia.rutas.data.sesion.AlmacenSesion
import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.domain.model.DatosPerfil
import com.nuevacalifornia.rutas.domain.model.EstadoSesion
import com.nuevacalifornia.rutas.domain.model.NuevoUsuario
import com.nuevacalifornia.rutas.domain.model.Rol
import com.nuevacalifornia.rutas.domain.model.SolicitudRecuperacion
import com.nuevacalifornia.rutas.domain.model.Usuario
import com.nuevacalifornia.rutas.domain.repository.AuthRepository
import com.nuevacalifornia.rutas.domain.repository.SesionRepository
import com.nuevacalifornia.rutas.domain.repository.UsuarioRepository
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

    override suspend fun contarPorCelularExcepto(celular: String, excluirId: Long) =
        filas.value.values.count { it.celular == celular && it.id != excluirId }

    override suspend fun actualizarDatos(id: Long, nombre: String, apellido: String, celular: String): Int {
        val fila = filas.value[id] ?: return 0
        check(filas.value.values.none { it.celular == celular && it.id != id }) { "UNIQUE celular" }
        filas.value = filas.value + (id to fila.copy(nombre = nombre, apellido = apellido, celular = celular))
        return 1
    }

    override suspend fun fotoDe(id: Long) = filas.value[id]?.fotoUri

    override suspend fun actualizarFoto(id: Long, fotoUri: String?): Int {
        val fila = filas.value[id] ?: return 0
        filas.value = filas.value + (id to fila.copy(fotoUri = fotoUri))
        return 1
    }
}

/** Sesión que el test puede abrir o cerrar a voluntad. */
class FakeSesionRepository(inicial: EstadoSesion = EstadoSesion.NoAutenticado) : SesionRepository {
    private val _estado = MutableStateFlow(inicial)
    override val estado: Flow<EstadoSesion> = _estado

    fun iniciar(usuario: Usuario) {
        _estado.value = EstadoSesion.Autenticado(usuario.id, usuario.rol)
    }

    override suspend fun cerrarSesion() {
        _estado.value = EstadoSesion.NoAutenticado
    }
}

/** Usuarios en memoria; registra las llamadas para que el test las verifique. */
class FakeUsuarioRepository(vararg iniciales: Usuario) : UsuarioRepository {
    private val usuarios = MutableStateFlow(iniciales.associateBy { it.id })
    var fallaPerfil: Throwable? = null
    var fallaFoto: Throwable? = null
    val perfiles = mutableListOf<DatosPerfil>()
    val fotos = mutableListOf<String?>()

    val actuales: Map<Long, Usuario> get() = usuarios.value

    override fun observarUsuario(id: Long): Flow<Usuario?> = usuarios.map { it[id] }

    override suspend fun actualizarPerfil(id: Long, datos: DatosPerfil): Result<Unit> {
        fallaPerfil?.let { return Result.failure(it) }
        val u = usuarios.value[id] ?: return Result.failure(ErrorDominio.NoEncontrado())
        perfiles += datos
        usuarios.value = usuarios.value + (id to u.copy(nombre = datos.nombre, apellido = datos.apellido, celular = datos.celular))
        return Result.success(Unit)
    }

    override suspend fun actualizarFoto(id: Long, origen: String?): Result<Unit> {
        fallaFoto?.let { return Result.failure(it) }
        val u = usuarios.value[id] ?: return Result.failure(ErrorDominio.NoEncontrado())
        fotos += origen
        usuarios.value = usuarios.value + (id to u.copy(fotoUri = origen?.let { "file:///fotos/u$id.jpg" }))
        return Result.success(Unit)
    }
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
