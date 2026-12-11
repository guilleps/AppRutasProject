package com.nuevacalifornia.rutas.domain

import com.nuevacalifornia.rutas.domain.model.Horario
import com.nuevacalifornia.rutas.domain.validacion.Validaciones
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacionesTest {

    @Test
    fun `correo valido e invalido`() {
        assertTrue(Validaciones.esCorreoValido("maria@demo.pe"))
        assertTrue(Validaciones.esCorreoValido("  ana.ruiz+rutas@upao.edu.pe "))
        assertFalse(Validaciones.esCorreoValido("maria@"))
        assertFalse(Validaciones.esCorreoValido("maria demo@pe.com"))
        assertFalse(Validaciones.esCorreoValido(""))
        assertFalse(Validaciones.esCorreoValido("a".repeat(250) + "@x.pe"))
    }

    @Test
    fun `normalizar correo quita espacios y pasa a minusculas`() {
        assertEquals("maria@demo.pe", Validaciones.normalizarCorreo("  Maria@Demo.PE "))
    }

    @Test
    fun `celular peruano de 9 digitos que empieza con 9`() {
        assertTrue(Validaciones.esCelularValido("912345678"))
        assertFalse(Validaciones.esCelularValido("812345678"))
        assertFalse(Validaciones.esCelularValido("91234567"))
        assertFalse(Validaciones.esCelularValido("9123456789"))
        assertFalse(Validaciones.esCelularValido("91234567a"))
    }

    @Test
    fun `nombre admite tildes y espacios pero no numeros`() {
        assertTrue(Validaciones.esNombreValido("María José"))
        assertTrue(Validaciones.esNombreValido("Núñez-O'Brien"))
        assertFalse(Validaciones.esNombreValido("A"))
        assertFalse(Validaciones.esNombreValido("Juan3"))
    }

    @Test
    fun `dni y codigo de recuperacion`() {
        assertTrue(Validaciones.esDniValido("12345678"))
        assertFalse(Validaciones.esDniValido("1234567"))
        assertTrue(Validaciones.esCodigoRecuperacionValido("012345"))
        assertFalse(Validaciones.esCodigoRecuperacionValido("12345"))
    }

    @Test
    fun `contrasena segura exige longitud, letra y numero`() {
        assertTrue(Validaciones.esContrasenaSegura("Rutas2026"))
        assertFalse(Validaciones.esContrasenaSegura("corta1"))
        assertFalse(Validaciones.esContrasenaSegura("solamenteletras"))
        assertFalse(Validaciones.esContrasenaSegura("1234567890"))
        assertFalse(Validaciones.esContrasenaSegura("a1".repeat(33)))
    }
}

class HorarioTest {

    private fun horario(inicio: String, fin: String) =
        Horario(rutaId = 1, horaPrimerBus = LocalTime.parse(inicio), horaUltimoBus = LocalTime.parse(fin), frecuenciaMinutos = 10)

    @Test
    fun `horario dentro del mismo dia`() {
        val h = horario("05:00", "23:00")
        assertTrue(h.enServicio(LocalTime.parse("05:00")))
        assertTrue(h.enServicio(LocalTime.parse("12:30")))
        assertTrue(h.enServicio(LocalTime.parse("23:00")))
        assertFalse(h.enServicio(LocalTime.parse("04:59")))
        assertFalse(h.enServicio(LocalTime.parse("23:01")))
    }

    @Test
    fun `horario que cruza la medianoche`() {
        val h = horario("05:00", "01:00")
        assertTrue(h.enServicio(LocalTime.parse("23:30")))
        assertTrue(h.enServicio(LocalTime.parse("00:30")))
        assertFalse(h.enServicio(LocalTime.parse("02:00")))
        assertFalse(h.enServicio(LocalTime.parse("04:59")))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `la frecuencia debe ser positiva`() {
        Horario(rutaId = 1, horaPrimerBus = LocalTime.NOON, horaUltimoBus = LocalTime.MIDNIGHT, frecuenciaMinutos = 0)
    }
}
