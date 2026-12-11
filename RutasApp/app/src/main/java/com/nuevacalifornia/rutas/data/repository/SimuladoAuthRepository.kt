package com.nuevacalifornia.rutas.data.repository

import com.nuevacalifornia.rutas.core.di.DefaultDispatcher
import com.nuevacalifornia.rutas.data.local.dao.UsuarioDao
import com.nuevacalifornia.rutas.data.local.entity.UsuarioEntity
import com.nuevacalifornia.rutas.data.mapper.aDominio
import com.nuevacalifornia.rutas.data.seed.CargaInicial
import com.nuevacalifornia.rutas.data.seguridad.HasherContrasena
import com.nuevacalifornia.rutas.data.seguridad.LimitadorIntentos
import com.nuevacalifornia.rutas.data.sesion.AlmacenSesion
import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.domain.model.NuevoUsuario
import com.nuevacalifornia.rutas.domain.model.Rol
import com.nuevacalifornia.rutas.domain.model.SolicitudRecuperacion
import com.nuevacalifornia.rutas.domain.model.Usuario
import com.nuevacalifornia.rutas.domain.repository.AuthRepository
import com.nuevacalifornia.rutas.domain.validacion.Validaciones
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * AutenticaciÃ³n en modo simulado (D8): las cuentas viven en Room y las contraseÃ±as se guardan
 * con hash PBKDF2. Medidas de seguridad aplicadas aunque sea una simulaciÃ³n:
 *
 * - Correo normalizado antes de buscar o guardar.
 * - Mismo costo de verificaciÃ³n exista o no el correo (hash seÃ±uelo), para no revelar cuentas.
 * - Bloqueo temporal tras varios fallos seguidos ([LimitadorIntentos]).
 * - Token de sesiÃ³n aleatorio de 256 bits.
 * - RecuperaciÃ³n con cÃ³digo de 6 dÃ­gitos de un solo uso, vigencia de 10 minutos y mÃ¡ximo
 *   5 intentos. La respuesta es la misma exista o no el correo.
 *
 * El cÃ³digo de recuperaciÃ³n se devuelve en `codigoDepuracion` solo porque aquÃ­ no hay servidor
 * que envÃ­e correos; la UI lo muestra Ãºnicamente en compilaciones debug.
 */
@Singleton
class SimuladoAuthRepository @Inject constructor(
    private val usuarioDao: UsuarioDao,
    private val hasher: HasherContrasena,
    private val almacenSesion: AlmacenSesion,
    private val cargaInicial: CargaInicial,
    private val limitador: LimitadorIntentos,
    private val reloj: Clock,
    @param:DefaultDispatcher private val cpu: CoroutineDispatcher,
) : AuthRepository {

    private data class CodigoPendiente(val codigo: String, val expira: Instant, val intentos: Int = 0)

    private val aleatorio = SecureRandom()
    private val mutexCodigos = Mutex()
    private val codigos = mutableMapOf<String, CodigoPendiente>()

    override suspend fun iniciarSesion(correo: String, contrasena: String): Result<Usuario> = resultado {
        cargaInicial.asegurarCargado()
        val clave = Validaciones.normalizarCorreo(correo)
        limitador.verificar(clave)

        val usuario = usuarioDao.buscarPorCorreo(clave)
        val hashGuardado = usuario?.hashContrasena ?: hasher.hashSenuelo
        val coincide = withContext(cpu) { hasher.verificar(contrasena, hashGuardado) }
        if (usuario == null || !coincide) {
            limitador.registrarFallo(clave)
            throw ErrorDominio.CredencialesInvalidas()
        }

        limitador.reiniciar(clave)
        val dominio = usuario.aDominio()
        almacenSesion.guardar(dominio.id, dominio.rol, generarToken())
        dominio
    }

    override suspend fun registrar(datos: NuevoUsuario): Result<Usuario> = resultado {
        cargaInicial.asegurarCargado()
        val correo = Validaciones.normalizarCorreo(datos.correo)
        val celular = datos.celular.trim()
        // La UI ya valida; se repite aquÃ­ porque el origen de datos nunca confÃ­a en el cliente.
        require(Validaciones.esNombreValido(datos.nombre)) { "Nombre invÃ¡lido" }
        require(Validaciones.esNombreValido(datos.apellido)) { "Apellido invÃ¡lido" }
        require(Validaciones.esCorreoValido(correo)) { "Correo invÃ¡lido" }
        require(Validaciones.esCelularValido(celular)) { "Celular invÃ¡lido" }
        require(Validaciones.esContrasenaSegura(datos.contrasena)) { "ContraseÃ±a insegura" }

        if (usuarioDao.buscarPorCorreo(correo) != null) throw ErrorDominio.CorreoYaRegistrado()
        if (usuarioDao.contarPorCelular(celular) > 0) throw ErrorDominio.CelularYaRegistrado()

        val hash = withContext(cpu) { hasher.hashear(datos.contrasena) }
        val entidad = UsuarioEntity(
            nombre = datos.nombre.trim(),
            apellido = datos.apellido.trim(),
            correo = correo,
            celular = celular,
            rol = Rol.PASAJERO.name, // El registro pÃºblico nunca crea administradores.
            fotoUri = null,
            hashContrasena = hash,
        )
        val id = usuarioDao.insertar(entidad)
        entidad.copy(id = id).aDominio()
    }

    override suspend fun solicitarRecuperacion(correo: String): Result<SolicitudRecuperacion> = resultado {
        val clave = Validaciones.normalizarCorreo(correo)
        require(Validaciones.esCorreoValido(clave)) { "Correo invÃ¡lido" }
        // Se genera un cÃ³digo exista o no la cuenta: el flujo es idÃ©ntico en ambos casos.
        val codigo = (0 until LONGITUD_CODIGO).joinToString("") { aleatorio.nextInt(10).toString() }
        mutexCodigos.withLock {
            codigos[clave] = CodigoPendiente(codigo, reloj.instant().plus(VIGENCIA_CODIGO))
        }
        SolicitudRecuperacion(codigoDepuracion = codigo)
    }

    override suspend fun validarCodigo(correo: String, codigo: String): Result<Unit> = resultado {
        comprobarCodigo(Validaciones.normalizarCorreo(correo), codigo.trim(), consumir = false)
    }

    override suspend fun restablecerContrasena(
        correo: String,
        codigo: String,
        nuevaContrasena: String,
    ): Result<Unit> = resultado {
        require(Validaciones.esContrasenaSegura(nuevaContrasena)) { "ContraseÃ±a insegura" }
        val clave = Validaciones.normalizarCorreo(correo)
        comprobarCodigo(clave, codigo.trim(), consumir = true)
        // Si la cuenta no existe se responde como un cÃ³digo invÃ¡lido, sin revelar el motivo.
        val usuario = usuarioDao.buscarPorCorreo(clave) ?: throw ErrorDominio.CodigoInvalido()
        val hash = withContext(cpu) { hasher.hashear(nuevaContrasena) }
        usuarioDao.actualizarHash(usuario.id, hash)
        limitador.reiniciar(clave)
    }

    private suspend fun comprobarCodigo(clave: String, codigo: String, consumir: Boolean) {
        mutexCodigos.withLock {
            val pendiente = codigos[clave] ?: throw ErrorDominio.CodigoInvalido()
            if (!reloj.instant().isBefore(pendiente.expira)) {
                codigos.remove(clave)
                throw ErrorDominio.CodigoExpirado()
            }
            val coincide = MessageDigest.isEqual(pendiente.codigo.toByteArray(), codigo.toByteArray())
            if (!coincide) {
                val intentos = pendiente.intentos + 1
                if (intentos >= MAX_INTENTOS_CODIGO) codigos.remove(clave)
                else codigos[clave] = pendiente.copy(intentos = intentos)
                throw ErrorDominio.CodigoInvalido()
            }
            if (consumir) codigos.remove(clave)
        }
    }

    private fun generarToken(): String {
        val bytes = ByteArray(BYTES_TOKEN).also(aleatorio::nextBytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private companion object {
        const val LONGITUD_CODIGO = 6
        const val MAX_INTENTOS_CODIGO = 5
        const val BYTES_TOKEN = 32
        val VIGENCIA_CODIGO: Duration = Duration.ofMinutes(10)
    }
}
