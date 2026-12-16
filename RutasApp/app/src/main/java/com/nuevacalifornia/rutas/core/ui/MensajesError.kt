package com.nuevacalifornia.rutas.core.ui

import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.domain.error.ErrorDominio.Campo

/**
 * Traduce un error a un mensaje para el usuario. Nunca se muestra `Throwable.message`:
 * podría exponer detalles internos (consultas, rutas de archivos) y no está traducido.
 */
fun Throwable.aMensaje(): UiText = when (this) {
    is ErrorDominio.CredencialesInvalidas -> UiText.de(R.string.error_credenciales)
    is ErrorDominio.DemasiadosIntentos -> UiText.de(R.string.error_demasiados_intentos, segundosRestantes)
    is ErrorDominio.CorreoYaRegistrado -> UiText.de(R.string.error_correo_registrado)
    is ErrorDominio.CelularYaRegistrado -> UiText.de(R.string.error_celular_registrado)
    is ErrorDominio.CodigoInvalido -> UiText.de(R.string.error_codigo_invalido)
    is ErrorDominio.CodigoExpirado -> UiText.de(R.string.error_codigo_expirado)
    is ErrorDominio.NoEncontrado -> UiText.de(R.string.error_no_encontrado)
    is ErrorDominio.SesionRequerida -> UiText.de(R.string.error_sesion_requerida)
    is ErrorDominio.ImagenInvalida -> UiText.de(R.string.error_imagen_invalida)
    is ErrorDominio.Duplicado -> UiText.de(
        when (campo) {
            Campo.LETRA_RUTA -> R.string.error_duplicado_letra
            Campo.PLACA -> R.string.error_duplicado_placa
            Campo.NUMERO_UNIDAD -> R.string.error_duplicado_numero
            Campo.DNI -> R.string.error_duplicado_dni
            Campo.LICENCIA -> R.string.error_duplicado_licencia
            Campo.TIPO_TARIFA -> R.string.error_duplicado_tarifa
            Campo.HORARIO_RUTA -> R.string.error_duplicado_horario
            Campo.CHOFER_ASIGNADO -> R.string.error_duplicado_chofer
        },
    )
    is IllegalArgumentException -> UiText.de(R.string.error_datos_invalidos)
    else -> UiText.de(R.string.error_inesperado)
}
