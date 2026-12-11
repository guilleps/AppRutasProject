package com.nuevacalifornia.rutas.domain.validacion

/**
 * Reglas de formato del dominio. Son funciones puras para poder probarlas sin Android.
 * La validación final siempre la repite el origen de datos (hoy Room, luego la API).
 */
object Validaciones {

    private val REGEX_CORREO = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val REGEX_NOMBRE = Regex("^[\\p{L}][\\p{L} '\\-]{1,49}$")
    private val REGEX_CELULAR_PE = Regex("^9\\d{8}$")
    private val REGEX_DNI = Regex("^\\d{8}$")
    private val REGEX_CODIGO = Regex("^\\d{6}$")

    const val LONGITUD_MINIMA_CONTRASENA = 8
    const val LONGITUD_MAXIMA_CONTRASENA = 64
    const val LONGITUD_MAXIMA_CORREO = 254

    /** Normaliza un correo para compararlo: sin espacios y en minúsculas. */
    fun normalizarCorreo(correo: String): String = correo.trim().lowercase()

    fun esCorreoValido(correo: String): Boolean {
        val c = correo.trim()
        return c.length <= LONGITUD_MAXIMA_CORREO && REGEX_CORREO.matches(c)
    }

    fun esNombreValido(nombre: String): Boolean = REGEX_NOMBRE.matches(nombre.trim())

    /** Celular peruano: 9 dígitos y empieza con 9. */
    fun esCelularValido(celular: String): Boolean = REGEX_CELULAR_PE.matches(celular.trim())

    fun esDniValido(dni: String): Boolean = REGEX_DNI.matches(dni.trim())

    fun esCodigoRecuperacionValido(codigo: String): Boolean = REGEX_CODIGO.matches(codigo.trim())

    /** Mínimo 8 caracteres, con al menos una letra y un número. */
    fun esContrasenaSegura(contrasena: String): Boolean =
        contrasena.length in LONGITUD_MINIMA_CONTRASENA..LONGITUD_MAXIMA_CONTRASENA &&
            contrasena.any { it.isLetter() } &&
            contrasena.any { it.isDigit() }

    // --- Catálogo de la empresa (módulo administrador) ---

    private val REGEX_LETRA_RUTA = Regex("^[A-Z]{1,2}$")
    private val REGEX_COLOR = Regex("^#[0-9A-Fa-f]{6}$")
    private val REGEX_PLACA = Regex("^[A-Z0-9]{3}-\\d{3}$")
    private val REGEX_NUMERO_UNIDAD = Regex("^\\d{1,4}$")
    private val REGEX_LICENCIA = Regex("^[A-Z]\\d{8}$")

    /** Categorías de licencia de conducir para transporte de pasajeros (MTC Perú). */
    val CATEGORIAS_LICENCIA = listOf("A-IIa", "A-IIb", "A-IIIa", "A-IIIb", "A-IIIc")

    val RANGO_CAPACIDAD = 1..120
    val RANGO_FRECUENCIA_MINUTOS = 1..120
    const val MIN_PUNTOS_RECORRIDO = 2
    const val MAX_PUNTOS_RECORRIDO = 300
    const val LONGITUD_MAXIMA_TEXTO_CORTO = 60
    const val LONGITUD_MAXIMA_DESCRIPCION = 120

    /** Una o dos letras mayúsculas (por ejemplo "A" o "AB"). */
    fun esLetraRutaValida(letra: String): Boolean = REGEX_LETRA_RUTA.matches(letra.trim())

    fun esColorHexValido(color: String): Boolean = REGEX_COLOR.matches(color.trim())

    /** Placa peruana: 3 caracteres alfanuméricos, guion y 3 dígitos (por ejemplo "T1A-101"). */
    fun esPlacaValida(placa: String): Boolean = REGEX_PLACA.matches(placa.trim().uppercase())

    fun esNumeroUnidadValido(numero: String): Boolean = REGEX_NUMERO_UNIDAD.matches(numero.trim())

    /** Licencia: una letra y los 8 dígitos del DNI (por ejemplo "Q12345678"). */
    fun esLicenciaValida(licencia: String): Boolean = REGEX_LICENCIA.matches(licencia.trim().uppercase())

    fun esCategoriaLicenciaValida(categoria: String): Boolean = categoria in CATEGORIAS_LICENCIA

    /** Texto obligatorio con longitud entre [min] y [max] caracteres (sin contar espacios de los bordes). */
    fun esTextoValido(texto: String, min: Int = 2, max: Int = LONGITUD_MAXIMA_TEXTO_CORTO): Boolean =
        texto.trim().length in min..max
}
