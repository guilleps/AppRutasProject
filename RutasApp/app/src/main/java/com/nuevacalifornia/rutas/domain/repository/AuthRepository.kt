package com.nuevacalifornia.rutas.domain.repository

import com.nuevacalifornia.rutas.domain.model.DatosPerfil
import com.nuevacalifornia.rutas.domain.model.EstadoSesion
import com.nuevacalifornia.rutas.domain.model.NuevoUsuario
import com.nuevacalifornia.rutas.domain.model.SolicitudRecuperacion
import com.nuevacalifornia.rutas.domain.model.Usuario
import kotlinx.coroutines.flow.Flow

/**
 * Autenticación (CU Loguearse, Registrarse, Recuperar contraseña).
 * Hoy la implementa el modo simulado (Room); en la Fase 6, la API Node.
 */
interface AuthRepository {
    /** Inicia sesión y la deja persistida. Falla con `ErrorDominio.CredencialesInvalidas`. */
    suspend fun iniciarSesion(correo: String, contrasena: String): Result<Usuario>

    /** Crea una cuenta de pasajero. No inicia sesión. */
    suspend fun registrar(datos: NuevoUsuario): Result<Usuario>

    /**
     * Pide un código de recuperación. Por seguridad responde igual exista o no el correo,
     * para no revelar qué correos están registrados.
     */
    suspend fun solicitarRecuperacion(correo: String): Result<SolicitudRecuperacion>

    suspend fun validarCodigo(correo: String, codigo: String): Result<Unit>

    suspend fun restablecerContrasena(correo: String, codigo: String, nuevaContrasena: String): Result<Unit>
}

/** Sesión actual. La observa la raíz de navegación para elegir el grafo por rol. */
interface SesionRepository {
    val estado: Flow<EstadoSesion>
    suspend fun cerrarSesion()
}

interface UsuarioRepository {
    fun observarUsuario(id: Long): Flow<Usuario?>

    /** CU Modificar cuenta. Falla con `ErrorDominio.CelularYaRegistrado` si otro usuario usa ese celular. */
    suspend fun actualizarPerfil(id: Long, datos: DatosPerfil): Result<Unit>

    /**
     * Cambia la foto de perfil. [origen] es la imagen elegida por la persona (URI de contenido);
     * `null` la quita. Falla con `ErrorDominio.ImagenInvalida` si no se puede leer.
     */
    suspend fun actualizarFoto(id: Long, origen: String?): Result<Unit>
}
