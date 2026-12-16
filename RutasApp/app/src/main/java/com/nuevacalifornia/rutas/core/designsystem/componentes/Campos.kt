package com.nuevacalifornia.rutas.core.designsystem.componentes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.domain.validacion.Validaciones
import kotlinx.coroutines.flow.drop

/**
 * Campo de texto con etiqueta, ícono y mensaje de error. Recorta la entrada a [maxCaracteres]
 * para evitar textos desmesurados desde la propia UI.
 */
@Composable
fun CampoTexto(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    @DrawableRes icono: Int? = null,
    error: UiText? = null,
    habilitado: Boolean = true,
    tipoTeclado: KeyboardType = KeyboardType.Text,
    accionIme: ImeAction = ImeAction.Next,
    onAccionIme: (() -> Unit)? = null,
    maxCaracteres: Int = 100,
    tipoAutocompletado: ContentType? = null,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = { onCambio(it.take(maxCaracteres)) },
        label = { Text(etiqueta) },
        leadingIcon = icono?.let { { Icon(painterResource(it), contentDescription = null) } },
        isError = error != null,
        supportingText = error?.let { { Text(it.asString()) } },
        enabled = habilitado,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = tipoTeclado, imeAction = accionIme),
        keyboardActions = KeyboardActions(onAny = { onAccionIme?.invoke() ?: defaultKeyboardAction(accionIme) }),
        modifier = modifier
            .fillMaxWidth()
            .semantics { tipoAutocompletado?.let { contentType = it } },
    )
}

/**
 * Texto de varias líneas con contador "n/[maxCaracteres]". Al llegar al límite no deja seguir
 * escribiendo (también recorta lo que se pegue) y muestra [mensajeLimite].
 */
@Composable
fun CampoTextoLargo(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    maxCaracteres: Int,
    mensajeLimite: String,
    modifier: Modifier = Modifier,
    error: UiText? = null,
    ayuda: String? = null,
    habilitado: Boolean = true,
) {
    val enLimite = valor.length >= maxCaracteres
    val contador = stringResource(R.string.contador_caracteres, valor.length, maxCaracteres)
    OutlinedTextField(
        value = valor,
        onValueChange = { onCambio(it.take(maxCaracteres)) },
        label = { Text(etiqueta) },
        isError = error != null || enLimite,
        supportingText = {
            Row {
                Text(
                    text = error?.asString() ?: if (enLimite) mensajeLimite else ayuda.orEmpty(),
                    modifier = Modifier.weight(1f),
                )
                Text(contador)
            }
        },
        enabled = habilitado,
        minLines = 5,
        maxLines = 10,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * Campo de contraseña (SecureTextField) con botón para mostrar u ocultar.
 *
 * - No se autocorrige ni se copia: el campo seguro desactiva copiar/cortar.
 * - El texto se guarda con `remember`, no con `rememberSaveable`, para que la contraseña nunca
 *   termine en el estado guardado de la Activity. Tras una rotación se recupera desde el ViewModel.
 */
@Composable
fun CampoContrasena(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    error: UiText? = null,
    habilitado: Boolean = true,
    accionIme: ImeAction = ImeAction.Done,
    onAccionIme: (() -> Unit)? = null,
    esNueva: Boolean = false,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    val estadoTexto = remember { TextFieldState(valor) }
    val cambio by rememberUpdatedState(onCambio)
    val valorActual by rememberUpdatedState(valor)

    // UI → ViewModel (solo lo que escribe la persona, no los cambios que vienen del ViewModel)
    LaunchedEffect(estadoTexto) {
        snapshotFlow { estadoTexto.text.toString() }
            .drop(1)
            .collect { if (it != valorActual) cambio(it) }
    }
    // ViewModel → UI (por ejemplo, cuando el ViewModel limpia la contraseña)
    LaunchedEffect(valor) {
        if (estadoTexto.text.toString() != valor) estadoTexto.setTextAndPlaceCursorAtEnd(valor)
    }

    OutlinedSecureTextField(
        state = estadoTexto,
        inputTransformation = InputTransformation.maxLengthTrim(Validaciones.LONGITUD_MAXIMA_CONTRASENA),
        textObfuscationMode = if (visible) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
        label = { Text(etiqueta) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_lock), contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    painterResource(if (visible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                    contentDescription = stringResource(
                        if (visible) R.string.ocultar_contrasena else R.string.mostrar_contrasena,
                    ),
                )
            }
        },
        isError = error != null,
        supportingText = error?.let { { Text(it.asString()) } },
        enabled = habilitado,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = accionIme,
            autoCorrectEnabled = false,
        ),
        onKeyboardAction = { accionPorDefecto -> onAccionIme?.invoke() ?: accionPorDefecto() },
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentType = if (esNueva) ContentType.NewPassword else ContentType.Password },
    )
}
