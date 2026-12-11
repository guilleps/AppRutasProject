package com.nuevacalifornia.rutas.data.seguridad

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hash de contraseñas con PBKDF2-HMAC-SHA256 y sal aleatoria por usuario.
 * Formato guardado: `pbkdf2_sha256$<iteraciones>$<sal base64>$<hash base64>`.
 *
 * Solo se usa en el modo simulado. Con la API Node (Fase 6) el hash se hará en el servidor
 * (bcrypt/argon2) y la app nunca guardará contraseñas.
 */
@Singleton
class HasherContrasena @Inject constructor() {

    private val aleatorio = SecureRandom()

    fun hashear(contrasena: String, iteraciones: Int = ITERACIONES): String {
        val sal = ByteArray(BYTES_SAL).also(aleatorio::nextBytes)
        val hash = derivar(contrasena, sal, iteraciones)
        return listOf(ALGORITMO, iteraciones.toString(), codificar(sal), codificar(hash)).joinToString(SEPARADOR)
    }

    /** Compara en tiempo constante para no filtrar información por tiempos de respuesta. */
    fun verificar(contrasena: String, guardado: String): Boolean {
        val partes = guardado.split(SEPARADOR)
        if (partes.size != 4 || partes[0] != ALGORITMO) return false
        val iteraciones = partes[1].toIntOrNull() ?: return false
        val sal = decodificar(partes[2]) ?: return false
        val esperado = decodificar(partes[3]) ?: return false
        val calculado = derivar(contrasena, sal, iteraciones)
        return MessageDigest.isEqual(esperado, calculado)
    }

    /** Hash de referencia para gastar el mismo tiempo cuando el correo no existe. */
    val hashSenuelo: String by lazy { hashear("senuelo-no-valido") }

    private fun derivar(contrasena: String, sal: ByteArray, iteraciones: Int): ByteArray {
        val chars = contrasena.toCharArray()
        val spec = PBEKeySpec(chars, sal, iteraciones, BITS_CLAVE)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    private fun codificar(bytes: ByteArray) = Base64.getEncoder().encodeToString(bytes)
    private fun decodificar(texto: String) = runCatching { Base64.getDecoder().decode(texto) }.getOrNull()

    private companion object {
        const val ALGORITMO = "pbkdf2_sha256"
        const val SEPARADOR = "$"
        const val ITERACIONES = 120_000
        const val BYTES_SAL = 16
        const val BITS_CLAVE = 256
    }
}
