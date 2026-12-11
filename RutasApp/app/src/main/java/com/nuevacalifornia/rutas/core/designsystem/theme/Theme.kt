package com.nuevacalifornia.rutas.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val EsquemaClaro = lightColorScheme(
    primary = VerdeOscuro,
    onPrimary = Color.White,
    primaryContainer = VerdeClaro,
    onPrimaryContainer = Color(0xFF1B3300),
    secondary = NaranjaAcento,
    onSecondary = Color.White,
    secondaryContainer = NaranjaClaro,
    onSecondaryContainer = Color(0xFF3A0B00),
    tertiary = Negro,
    onTertiary = Color.White,
    background = GrisFondo,
    onBackground = Negro,
    surface = GrisSuperficie,
    onSurface = Negro,
    outline = GrisContorno,
    error = RojoError,
    onError = Color.White,
)

private val EsquemaOscuro = darkColorScheme(
    primary = VerdeMarca,
    onPrimary = Color(0xFF1B3300),
    primaryContainer = VerdeOscuro,
    onPrimaryContainer = VerdeClaro,
    secondary = Color(0xFFFFB59D),
    onSecondary = Color(0xFF5E1600),
    tertiary = Color(0xFFE6E6E6),
    onTertiary = Negro,
)

/** Colores propios de la marca que no encajan en el esquema de Material. */
@Immutable
data class ColoresMarca(
    val tituloVerde: Color,
    val enlace: Color,
    val botonPrincipal: Color,
    val textoBotonPrincipal: Color,
    val barraNavegacion: Color,
)

private val MarcaClara = ColoresMarca(
    tituloVerde = VerdeMarca,
    enlace = NaranjaAcento,
    botonPrincipal = Negro,
    textoBotonPrincipal = Color.White,
    barraNavegacion = VerdeClaro,
)

private val MarcaOscura = ColoresMarca(
    tituloVerde = VerdeMarca,
    enlace = Color(0xFFFFB59D),
    botonPrincipal = Color(0xFFE6E6E6),
    textoBotonPrincipal = Negro,
    barraNavegacion = Color(0xFF26331A),
)

val LocalColoresMarca = staticCompositionLocalOf { MarcaClara }

/**
 * Tema de la app. Sin colores dinámicos (Material You) para mantener la identidad
 * de la empresa en todos los dispositivos.
 */
@Composable
fun RutasTheme(
    oscuro: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalColoresMarca provides if (oscuro) MarcaOscura else MarcaClara,
    ) {
        MaterialTheme(
            colorScheme = if (oscuro) EsquemaOscuro else EsquemaClaro,
            typography = Tipografia,
            content = content,
        )
    }
}

/** Acceso corto: `RutasTheme.marca.enlace`. */
object RutasTheme {
    val marca: ColoresMarca
        @Composable get() = LocalColoresMarca.current
}
