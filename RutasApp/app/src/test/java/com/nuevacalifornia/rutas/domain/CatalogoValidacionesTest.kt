package com.nuevacalifornia.rutas.domain

import com.nuevacalifornia.rutas.domain.validacion.Montos
import com.nuevacalifornia.rutas.domain.validacion.Validaciones
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MontosTest {

    @Test
    fun `convierte soles a centimos con punto o coma`() {
        assertEquals(250, Montos.aCentimos("2.5"))
        assertEquals(250, Montos.aCentimos("2,50"))
        assertEquals(300, Montos.aCentimos(" 3 "))
        assertEquals(5, Montos.aCentimos("0.05"))
    }

    @Test
    fun `rechaza montos mal escritos`() {
        assertNull(Montos.aCentimos(""))
        assertNull(Montos.aCentimos("2.505"))
        assertNull(Montos.aCentimos("1.2.3"))
        assertNull(Montos.aCentimos("-1"))
        assertNull(Montos.aCentimos("1000"))
        assertNull(Montos.aCentimos("abc"))
    }

    @Test
    fun `da formato con dos decimales sin depender del idioma del telefono`() {
        assertEquals("2.50", Montos.aTexto(250))
        assertEquals("0.05", Montos.aTexto(5))
        assertEquals("50.00", Montos.aTexto(Montos.MAXIMO_CENTIMOS))
    }

    @Test
    fun `el precio debe ser mayor a cero y no pasar el tope`() {
        assertTrue(Montos.esPrecioValido(1))
        assertTrue(Montos.esPrecioValido(Montos.MAXIMO_CENTIMOS))
        assertFalse(Montos.esPrecioValido(0))
        assertFalse(Montos.esPrecioValido(Montos.MAXIMO_CENTIMOS + 1))
        assertFalse(Montos.esPrecioValido(null))
    }
}

class CatalogoValidacionesTest {

    @Test
    fun `letra de ruta de una o dos mayusculas`() {
        assertTrue(Validaciones.esLetraRutaValida("A"))
        assertTrue(Validaciones.esLetraRutaValida("AB"))
        assertFalse(Validaciones.esLetraRutaValida("a"))
        assertFalse(Validaciones.esLetraRutaValida("ABC"))
        assertFalse(Validaciones.esLetraRutaValida("1"))
    }

    @Test
    fun `color hexadecimal de seis digitos`() {
        assertTrue(Validaciones.esColorHexValido("#2E7D32"))
        assertTrue(Validaciones.esColorHexValido("#2e7d32"))
        assertFalse(Validaciones.esColorHexValido("2E7D32"))
        assertFalse(Validaciones.esColorHexValido("#FFF"))
        assertFalse(Validaciones.esColorHexValido("#GGGGGG"))
    }

    @Test
    fun `placa y numero de unidad`() {
        assertTrue(Validaciones.esPlacaValida("T1A-101"))
        assertTrue(Validaciones.esPlacaValida("t1a-101"))
        assertFalse(Validaciones.esPlacaValida("T1A101"))
        assertFalse(Validaciones.esPlacaValida("T1A-10A"))
        assertTrue(Validaciones.esNumeroUnidadValido("001"))
        assertFalse(Validaciones.esNumeroUnidadValido("12345"))
        assertFalse(Validaciones.esNumeroUnidadValido("1A"))
    }

    @Test
    fun `licencia y categoria`() {
        assertTrue(Validaciones.esLicenciaValida("Q12345678"))
        assertFalse(Validaciones.esLicenciaValida("Q1234567"))
        assertFalse(Validaciones.esLicenciaValida("123456789"))
        assertTrue(Validaciones.esCategoriaLicenciaValida("A-IIIb"))
        assertFalse(Validaciones.esCategoriaLicenciaValida("B-I"))
    }

    @Test
    fun `texto con longitud acotada sin contar espacios de los bordes`() {
        assertTrue(Validaciones.esTextoValido("Pasaje", min = 2, max = 10))
        assertFalse(Validaciones.esTextoValido("  a  ", min = 2, max = 10))
        assertFalse(Validaciones.esTextoValido("x".repeat(11), min = 2, max = 10))
    }
}
