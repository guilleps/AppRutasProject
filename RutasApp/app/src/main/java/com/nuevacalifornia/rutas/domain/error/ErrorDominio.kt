package com.nuevacalifornia.rutas.domain.error

/**
 * Errores esperables del negocio. Los repositorios los devuelven dentro de `Result.failure`
 * y la UI los traduce a mensajes (ver `core/ui/MensajesError.kt`).
 * Son clases (no objetos) para que cada falla tenga su propio stack trace.
 */
sealed class ErrorDominio(mensaje: String) : Exception(mensaje) {
    class CredencialesInvalidas : ErrorDominio("Credenciales inválidas")
    class DemasiadosIntentos(val segundosRestantes: Long) :
        ErrorDominio("Demasiados intentos; reintentar en $segundosRestantes s")

    class CorreoYaRegistrado : ErrorDominio("El correo ya está registrado")
    class CelularYaRegistrado : ErrorDominio("El celular ya está registrado")
    class CodigoInvalido : ErrorDominio("Código de recuperación inválido")
    class CodigoExpirado : ErrorDominio("Código de recuperación expirado")

    /** Viola una restricción de unicidad (letra de ruta, placa, DNI, tipo de tarifa por ruta…). */
    class Duplicado(val campo: Campo) : ErrorDominio("Valor duplicado en $campo")
    class NoEncontrado : ErrorDominio("Registro no encontrado")

    /** La operación necesita un usuario con sesión iniciada y no lo hay (por ejemplo, la sesión se cerró). */
    class SesionRequerida : ErrorDominio("Se requiere una sesión activa")

    /** No se pudo leer o guardar la foto elegida. */
    class ImagenInvalida : ErrorDominio("Imagen inválida")

    enum class Campo { LETRA_RUTA, PLACA, NUMERO_UNIDAD, DNI, LICENCIA, TIPO_TARIFA, HORARIO_RUTA, CHOFER_ASIGNADO }
}
