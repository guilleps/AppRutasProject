package com.nuevacalifornia.rutas.core.designsystem.componentes

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.designsystem.theme.RutasTheme
import androidx.compose.ui.res.stringResource

/** Botón principal: píldora negra a todo el ancho, como en las apps anteriores. */
@Composable
fun BotonPrimario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    cargando: Boolean = false,
) {
    val marca = RutasTheme.marca
    val descripcionCarga = stringResource(R.string.cargando)
    Button(
        onClick = onClick,
        enabled = habilitado && !cargando,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .semantics { if (cargando) stateDescription = descripcionCarga },
        colors = ButtonDefaults.buttonColors(
            containerColor = marca.botonPrincipal,
            contentColor = marca.textoBotonPrincipal,
        ),
    ) {
        if (cargando) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = marca.textoBotonPrincipal,
                strokeWidth = 2.dp,
            )
        } else {
            Text(texto)
        }
    }
}

/** Botón secundario con borde, para acciones alternativas (por ejemplo, "Crear cuenta"). */
@Composable
fun BotonSecundario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = habilitado,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
    ) {
        Text(texto)
    }
}

/** Enlace naranja (por ejemplo, "¿Olvidaste tu contraseña?"). */
@Composable
fun BotonTexto(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
) {
    TextButton(
        onClick = onClick,
        enabled = habilitado,
        modifier = modifier,
        colors = ButtonDefaults.textButtonColors(contentColor = RutasTheme.marca.enlace),
    ) {
        Text(texto)
    }
}
