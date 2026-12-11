package com.nuevacalifornia.rutas.feature.auth

import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.domain.validacion.Validaciones

/**
 * Traduce las reglas de [Validaciones] a mensajes por campo. Devuelve `null` si el valor es válido.
 * Las reglas viven en el dominio; aquí solo se decide qué mensaje mostrar.
 */
internal object ValidacionCampos {
    private val obligatorio = UiText.de(R.string.error_campo_obligatorio)

    fun correo(valor: String): UiText? = when {
        valor.isBlank() -> obligatorio
        !Validaciones.esCorreoValido(valor) -> UiText.de(R.string.error_correo_invalido)
        else -> null
    }

    fun requerido(valor: String): UiText? = if (valor.isEmpty()) obligatorio else null

    fun nombre(valor: String): UiText? = when {
        valor.isBlank() -> obligatorio
        !Validaciones.esNombreValido(valor) -> UiText.de(R.string.error_nombre_invalido)
        else -> null
    }

    fun celular(valor: String): UiText? = when {
        valor.isBlank() -> obligatorio
        !Validaciones.esCelularValido(valor) -> UiText.de(R.string.error_celular_invalido)
        else -> null
    }

    fun contrasenaNueva(valor: String): UiText? = when {
        valor.isEmpty() -> obligatorio
        !Validaciones.esContrasenaSegura(valor) -> UiText.de(R.string.error_contrasena_insegura)
        else -> null
    }

    fun confirmacion(contrasena: String, confirmacion: String): UiText? = when {
        confirmacion.isEmpty() -> obligatorio
        confirmacion != contrasena -> UiText.de(R.string.error_contrasenas_distintas)
        else -> null
    }

    fun codigo(valor: String): UiText? = when {
        valor.isEmpty() -> obligatorio
        !Validaciones.esCodigoRecuperacionValido(valor) -> UiText.de(R.string.error_codigo_formato)
        else -> null
    }

    /** Filtros de entrada: solo dígitos y longitud máxima. */
    fun soloDigitos(valor: String, max: Int): String = valor.filter(Char::isDigit).take(max)
}
