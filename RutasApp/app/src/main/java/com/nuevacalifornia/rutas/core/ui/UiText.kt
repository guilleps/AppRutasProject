package com.nuevacalifornia.rutas.core.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource

/**
 * Texto para la UI que el ViewModel puede producir sin depender de `Context`:
 * así los ViewModels se prueban con JUnit puro y los textos siguen traducibles.
 */
@Immutable
sealed interface UiText {
    data class Recurso(@param:StringRes val id: Int, val args: List<Any> = emptyList()) : UiText
    data class Literal(val valor: String) : UiText

    @Composable
    fun asString(): String = when (this) {
        is Recurso -> stringResource(id, *args.toTypedArray())
        is Literal -> valor
    }

    fun asString(context: Context): String = when (this) {
        is Recurso -> context.getString(id, *args.toTypedArray())
        is Literal -> valor
    }

    companion object {
        fun de(@StringRes id: Int, vararg args: Any): UiText = Recurso(id, args.toList())
    }
}
