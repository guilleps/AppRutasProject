package com.nuevacalifornia.rutas.feature.admin.comun

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.designsystem.componentes.DialogoConfirmacion
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.domain.model.TipoTarifa
import com.nuevacalifornia.rutas.domain.validacion.Montos
import com.nuevacalifornia.rutas.domain.validacion.Validaciones

@get:StringRes
val TipoTarifa.etiqueta: Int
    get() = when (this) {
        TipoTarifa.GENERAL -> R.string.tipo_tarifa_general
        TipoTarifa.UNIVERSITARIO -> R.string.tipo_tarifa_universitario
        TipoTarifa.ESCOLAR -> R.string.tipo_tarifa_escolar
        TipoTarifa.ADULTO_MAYOR -> R.string.tipo_tarifa_adulto_mayor
    }

/** Mensajes de validación compartidos por los formularios del administrador. */
internal object Errores {
    val obligatorio = UiText.de(R.string.error_campo_obligatorio)
    val seleccion = UiText.de(R.string.error_seleccion_obligatoria)

    fun texto(valor: String, min: Int = 2, max: Int = Validaciones.LONGITUD_MAXIMA_TEXTO_CORTO): UiText? = when {
        valor.isBlank() -> obligatorio
        !Validaciones.esTextoValido(valor, min, max) -> UiText.de(R.string.error_texto_longitud, min, max)
        else -> null
    }

    fun entero(valor: String, rango: IntRange): UiText? {
        if (valor.isBlank()) return obligatorio
        val n = valor.toIntOrNull()
        return if (n == null || n !in rango) UiText.de(R.string.error_rango, rango.first, rango.last) else null
    }

    fun precio(valor: String): UiText? = when {
        valor.isBlank() -> obligatorio
        !Montos.esPrecioValido(Montos.aCentimos(valor)) ->
            UiText.de(R.string.error_precio, Montos.aTexto(Montos.MAXIMO_CENTIMOS))
        else -> null
    }

    fun formato(valor: String, valido: (String) -> Boolean, mensaje: Int): UiText? = when {
        valor.isBlank() -> obligatorio
        !valido(valor) -> UiText.de(mensaje)
        else -> null
    }
}

/**
 * Confirmación de borrado (RNF: ventanas de confirmación). [objeto] completa la pregunta
 * "¿Eliminar …?" y [detalle] explica las consecuencias.
 */
@Composable
fun DialogoEliminar(
    objeto: String,
    detalle: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit,
) {
    DialogoConfirmacion(
        titulo = stringResource(R.string.eliminar_titulo, objeto),
        mensaje = detalle,
        textoConfirmar = stringResource(R.string.accion_eliminar),
        onConfirmar = onConfirmar,
        onDescartar = onCancelar,
    )
}
