package com.nuevacalifornia.rutas.data.seguridad

import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Limita los intentos fallidos de inicio de sesión por correo para frenar ataques de fuerza bruta.
 * Tras [MAX_FALLOS] fallos seguidos, bloquea ese correo durante [BLOQUEO].
 *
 * Vive en memoria porque solo protege el modo simulado; en la Fase 6 lo hará el servidor.
 */
@Singleton
class LimitadorIntentos @Inject constructor(
    private val reloj: Clock,
) {
    private data class Registro(val fallos: Int, val bloqueadoHasta: Instant?)

    private val mutex = Mutex()
    private val registros = mutableMapOf<String, Registro>()

    /** Lanza [ErrorDominio.DemasiadosIntentos] si la clave está bloqueada. */
    suspend fun verificar(clave: String) {
        mutex.withLock {
            val hasta = registros[clave]?.bloqueadoHasta ?: return
            val ahora = reloj.instant()
            if (ahora.isBefore(hasta)) {
                val segundos = Duration.between(ahora, hasta).seconds.coerceAtLeast(1)
                throw ErrorDominio.DemasiadosIntentos(segundos)
            }
            registros.remove(clave)
        }
    }

    suspend fun registrarFallo(clave: String) {
        mutex.withLock {
            val fallos = (registros[clave]?.fallos ?: 0) + 1
            registros[clave] = if (fallos >= MAX_FALLOS) {
                Registro(fallos = 0, bloqueadoHasta = reloj.instant().plus(BLOQUEO))
            } else {
                Registro(fallos = fallos, bloqueadoHasta = null)
            }
        }
    }

    suspend fun reiniciar(clave: String) {
        mutex.withLock { registros.remove(clave) }
    }

    companion object {
        const val MAX_FALLOS = 5
        val BLOQUEO: Duration = Duration.ofSeconds(30)
    }
}
