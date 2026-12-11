package com.nuevacalifornia.rutas.domain.validacion

/**
 * Conversión de montos en soles. Internamente siempre se usan céntimos (`Int`) para no
 * arrastrar errores de redondeo de `Double`.
 */
object Montos {
    /** Tope razonable para un pasaje urbano: S/ 50.00. */
    const val MAXIMO_CENTIMOS = 5_000

    private val REGEX_SOLES = Regex("^\\d{1,3}([.,]\\d{1,2})?$")

    /** "2.5" → 250, "2,50" → 250, "3" → 300. Devuelve `null` si el texto no es un monto válido. */
    fun aCentimos(texto: String): Int? {
        val limpio = texto.trim()
        if (!REGEX_SOLES.matches(limpio)) return null
        val partes = limpio.replace(',', '.').split('.')
        val soles = partes[0].toInt()
        val centimos = partes.getOrNull(1)?.padEnd(2, '0')?.toInt() ?: 0
        return soles * 100 + centimos
    }

    /** 250 → "2.50" (sin símbolo; la UI agrega "S/"). */
    fun aTexto(centimos: Int): String = String.format(java.util.Locale.ROOT, "%d.%02d", centimos / 100, centimos % 100)

    fun esPrecioValido(centimos: Int?): Boolean = centimos != null && centimos in 1..MAXIMO_CENTIMOS
}
