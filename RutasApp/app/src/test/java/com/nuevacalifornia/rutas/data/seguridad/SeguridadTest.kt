package com.nuevacalifornia.rutas.data.seguridad

import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.testutil.RelojControlado
import java.time.Duration
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class HasherContrasenaTest {

    private val hasher = HasherContrasena()

    @Test
    fun `verifica la contrasena correcta y rechaza otra`() {
        val hash = hasher.hashear("Rutas2026", iteraciones = 1_000)
        assertTrue(hasher.verificar("Rutas2026", hash))
        assertFalse(hasher.verificar("rutas2026", hash))
        assertFalse(hasher.verificar("", hash))
    }

    @Test
    fun `la sal hace que dos hashes de la misma contrasena sean distintos`() {
        val a = hasher.hashear("Rutas2026", iteraciones = 1_000)
        val b = hasher.hashear("Rutas2026", iteraciones = 1_000)
        assertNotEquals(a, b)
        assertFalse("No debe contener la contraseña en claro", a.contains("Rutas2026"))
    }

    @Test
    fun `formato pbkdf2 con iteraciones por defecto`() {
        val partes = hasher.hashear("Rutas2026").split("$")
        assertEquals(4, partes.size)
        assertEquals("pbkdf2_sha256", partes[0])
        assertEquals("120000", partes[1])
    }

    @Test
    fun `un hash mal formado nunca verifica`() {
        assertFalse(hasher.verificar("x", "texto-plano"))
        assertFalse(hasher.verificar("x", "pbkdf2_sha256\$abc\$sal\$hash"))
        assertFalse(hasher.verificar("x", "md5\$1\$AAAA\$AAAA"))
    }
}

class LimitadorIntentosTest {

    private val reloj = RelojControlado()
    private val limitador = LimitadorIntentos(reloj)

    @Test
    fun `bloquea tras 5 fallos y libera al pasar el tiempo`() = runTest {
        repeat(LimitadorIntentos.MAX_FALLOS) { limitador.registrarFallo("a@b.pe") }

        try {
            limitador.verificar("a@b.pe")
            fail("Debía estar bloqueado")
        } catch (e: ErrorDominio.DemasiadosIntentos) {
            assertEquals(30, e.segundosRestantes)
        }
        // Otro correo no se ve afectado.
        limitador.verificar("otro@b.pe")

        reloj.avanzar(LimitadorIntentos.BLOQUEO)
        limitador.verificar("a@b.pe")
    }

    @Test
    fun `reiniciar borra los fallos acumulados`() = runTest {
        repeat(LimitadorIntentos.MAX_FALLOS - 1) { limitador.registrarFallo("a@b.pe") }
        limitador.reiniciar("a@b.pe")
        limitador.registrarFallo("a@b.pe")
        limitador.verificar("a@b.pe")
    }

    @Test
    fun `los segundos restantes bajan con el tiempo`() = runTest {
        repeat(LimitadorIntentos.MAX_FALLOS) { limitador.registrarFallo("a@b.pe") }
        reloj.avanzar(Duration.ofSeconds(20))
        try {
            limitador.verificar("a@b.pe")
            fail("Debía estar bloqueado")
        } catch (e: ErrorDominio.DemasiadosIntentos) {
            assertEquals(10, e.segundosRestantes)
        }
    }
}
