package com.nuevacalifornia.rutas.core.designsystem.componentes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.ui.LocalAvisos
import com.nuevacalifornia.rutas.core.ui.UiText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RutasTopBar(
    titulo: String,
    modifier: Modifier = Modifier,
    onAtras: (() -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = { Text(titulo) },
        modifier = modifier,
        navigationIcon = {
            if (onAtras != null) {
                IconButton(onClick = onAtras) {
                    Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.accion_atras))
                }
            }
        },
        actions = acciones,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    )
}

/**
 * Estructura base de una pantalla: barra superior con el título y los mensajes breves del grafo
 * ([LocalAvisos]). [onAtras] nulo = raíz de una pestaña, sin flecha de volver.
 */
@Composable
fun Pantalla(
    titulo: String,
    modifier: Modifier = Modifier,
    onAtras: (() -> Unit)? = null,
    acciones: @Composable RowScope.() -> Unit = {},
    contenido: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = { RutasTopBar(titulo = titulo, onAtras = onAtras, acciones = acciones) },
        snackbarHost = { SnackbarHost(LocalAvisos.current.host) },
        content = contenido,
    )
}

@Composable
fun PantallaCargando(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
fun EstadoVacio(
    titulo: String,
    modifier: Modifier = Modifier,
    detalle: String? = null,
    @DrawableRes icono: Int = R.drawable.ic_info,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painterResource(icono),
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text(titulo, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        if (detalle != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                detalle,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Marcador para pantallas de fases posteriores del plan. */
@Composable
fun EnConstruccion(fase: String, modifier: Modifier = Modifier) {
    EstadoVacio(
        titulo = stringResource(R.string.en_construccion_titulo),
        detalle = stringResource(R.string.en_construccion_detalle, fase),
        icono = R.drawable.ic_schedule,
        modifier = modifier,
    )
}

/** Mensaje destacado (error o aviso). Se anuncia a lectores de pantalla al aparecer. */
@Composable
fun Mensaje(
    texto: UiText,
    modifier: Modifier = Modifier,
    esError: Boolean = true,
) {
    val colores = MaterialTheme.colorScheme
    Surface(
        color = if (esError) colores.errorContainer else colores.primaryContainer,
        contentColor = if (esError) colores.onErrorContainer else colores.onPrimaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(texto.asString(), modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun DialogoConfirmacion(
    titulo: String,
    mensaje: String,
    textoConfirmar: String,
    onConfirmar: () -> Unit,
    onDescartar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDescartar,
        title = { Text(titulo) },
        text = { Text(mensaje) },
        confirmButton = { TextButton(onClick = onConfirmar) { Text(textoConfirmar) } },
        dismissButton = { TextButton(onClick = onDescartar) { Text(stringResource(R.string.accion_cancelar)) } },
    )
}
