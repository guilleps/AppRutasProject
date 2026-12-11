package com.nuevacalifornia.rutas.feature.auth.login

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.designsystem.componentes.BotonPrimario
import com.nuevacalifornia.rutas.core.designsystem.componentes.BotonSecundario
import com.nuevacalifornia.rutas.core.designsystem.componentes.BotonTexto
import com.nuevacalifornia.rutas.core.designsystem.componentes.CampoContrasena
import com.nuevacalifornia.rutas.core.designsystem.componentes.CampoTexto
import com.nuevacalifornia.rutas.core.designsystem.componentes.Mensaje
import com.nuevacalifornia.rutas.core.designsystem.theme.RutasTheme
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.feature.auth.AvisoLogin
import com.nuevacalifornia.rutas.feature.auth.LoginKey
import com.nuevacalifornia.rutas.feature.auth.componentes.EncabezadoAuth
import com.nuevacalifornia.rutas.feature.auth.componentes.FormularioAuth

@Composable
fun LoginRoute(
    clave: LoginKey,
    onCrearCuenta: () -> Unit,
    onRecuperar: () -> Unit,
) {
    val viewModel = hiltViewModel<LoginViewModel, LoginViewModel.Factory>(
        creationCallback = { fabrica -> fabrica.create(clave.correo) },
    )
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LoginScreen(
        estado = estado,
        aviso = clave.aviso,
        onEvento = viewModel::onEvento,
        onCrearCuenta = onCrearCuenta,
        onRecuperar = onRecuperar,
    )
}

@Composable
fun LoginScreen(
    estado: LoginUiState,
    aviso: AvisoLogin?,
    onEvento: (LoginEvento) -> Unit,
    onCrearCuenta: () -> Unit,
    onRecuperar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    Surface(modifier, color = MaterialTheme.colorScheme.background) {
        FormularioAuth(Modifier.safeDrawingPadding()) {
            Spacer(Modifier.height(24.dp))
            EncabezadoAuth(
                titulo = stringResource(R.string.login_titulo),
                descripcion = stringResource(R.string.login_descripcion),
            )
            aviso?.let {
                val texto = when (it) {
                    AvisoLogin.CUENTA_CREADA -> R.string.aviso_cuenta_creada
                    AvisoLogin.CONTRASENA_RESTABLECIDA -> R.string.aviso_contrasena_restablecida
                }
                Mensaje(UiText.de(texto), esError = false)
            }
            CampoTexto(
                valor = estado.correo,
                onCambio = { onEvento(LoginEvento.CorreoCambiado(it)) },
                etiqueta = stringResource(R.string.campo_correo),
                icono = R.drawable.ic_email,
                error = estado.errorCorreo,
                habilitado = !estado.cargando,
                tipoTeclado = KeyboardType.Email,
                maxCaracteres = 254,
                tipoAutocompletado = ContentType.Username,
            )
            CampoContrasena(
                valor = estado.contrasena,
                onCambio = { onEvento(LoginEvento.ContrasenaCambiada(it)) },
                etiqueta = stringResource(R.string.campo_contrasena),
                error = estado.errorContrasena,
                habilitado = !estado.cargando,
                onAccionIme = {
                    focus.clearFocus()
                    onEvento(LoginEvento.Entrar)
                },
            )
            BotonTexto(
                texto = stringResource(R.string.login_recuperar),
                onClick = onRecuperar,
                habilitado = !estado.cargando,
                modifier = Modifier.align(Alignment.End),
            )
            estado.error?.let { Mensaje(it) }
            BotonPrimario(
                texto = stringResource(R.string.login_entrar),
                onClick = {
                    focus.clearFocus()
                    onEvento(LoginEvento.Entrar)
                },
                cargando = estado.cargando,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.login_sin_cuenta),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth(),
            )
            BotonSecundario(
                texto = stringResource(R.string.login_crear_cuenta),
                onClick = onCrearCuenta,
                habilitado = !estado.cargando,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginPreview() {
    RutasTheme {
        LoginScreen(
            estado = LoginUiState(correo = "maria@demo.pe"),
            aviso = AvisoLogin.CUENTA_CREADA,
            onEvento = {},
            onCrearCuenta = {},
            onRecuperar = {},
        )
    }
}
