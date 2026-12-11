package com.nuevacalifornia.rutas.feature.auth.recuperar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.designsystem.componentes.BotonPrimario
import com.nuevacalifornia.rutas.core.designsystem.componentes.BotonTexto
import com.nuevacalifornia.rutas.core.designsystem.componentes.CampoContrasena
import com.nuevacalifornia.rutas.core.designsystem.componentes.CampoTexto
import com.nuevacalifornia.rutas.core.designsystem.componentes.Mensaje
import com.nuevacalifornia.rutas.core.designsystem.componentes.RutasTopBar
import com.nuevacalifornia.rutas.core.designsystem.theme.RutasTheme
import com.nuevacalifornia.rutas.core.ui.RecolectarEfectos
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.feature.auth.componentes.EncabezadoAuth
import com.nuevacalifornia.rutas.feature.auth.componentes.FormularioAuth

@Composable
fun RecuperarRoute(
    onAtras: () -> Unit,
    onRestablecida: (correo: String) -> Unit,
    viewModel: RecuperarViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    RecolectarEfectos(viewModel.efectos) { efecto ->
        when (efecto) {
            is RecuperarEfecto.Restablecida -> onRestablecida(efecto.correo)
            RecuperarEfecto.Salir -> onAtras()
        }
    }
    // El botón Atrás del sistema retrocede un paso dentro del flujo antes de salir.
    BackHandler(enabled = estado.paso != PasoRecuperacion.CORREO) {
        viewModel.onEvento(RecuperarEvento.PasoAnterior)
    }
    RecuperarScreen(estado = estado, onEvento = viewModel::onEvento)
}

@Composable
fun RecuperarScreen(
    estado: RecuperarUiState,
    onEvento: (RecuperarEvento) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    val habilitado = !estado.cargando
    Scaffold(
        modifier = modifier,
        topBar = {
            RutasTopBar(
                titulo = stringResource(R.string.recuperar_titulo),
                onAtras = { onEvento(RecuperarEvento.PasoAnterior) },
            )
        },
    ) { padding ->
        FormularioAuth(Modifier.padding(padding)) {
            when (estado.paso) {
                PasoRecuperacion.CORREO -> {
                    EncabezadoAuth(
                        titulo = stringResource(R.string.recuperar_titulo),
                        descripcion = stringResource(R.string.recuperar_paso_correo),
                    )
                    CampoTexto(
                        valor = estado.correo,
                        onCambio = { onEvento(RecuperarEvento.CorreoCambiado(it)) },
                        etiqueta = stringResource(R.string.campo_correo),
                        icono = R.drawable.ic_email,
                        error = estado.errorCorreo,
                        habilitado = habilitado,
                        tipoTeclado = KeyboardType.Email,
                        accionIme = ImeAction.Done,
                        onAccionIme = { onEvento(RecuperarEvento.EnviarCodigo) },
                        maxCaracteres = 254,
                        tipoAutocompletado = ContentType.EmailAddress,
                    )
                    estado.error?.let { Mensaje(it) }
                    BotonPrimario(
                        texto = stringResource(R.string.recuperar_enviar),
                        onClick = {
                            focus.clearFocus()
                            onEvento(RecuperarEvento.EnviarCodigo)
                        },
                        cargando = estado.cargando,
                    )
                }

                PasoRecuperacion.CODIGO -> {
                    EncabezadoAuth(
                        titulo = stringResource(R.string.recuperar_titulo),
                        descripcion = stringResource(R.string.recuperar_codigo_enviado),
                    )
                    estado.codigoDepuracion?.let {
                        Mensaje(UiText.de(R.string.recuperar_codigo_depuracion, it), esError = false)
                    }
                    CampoTexto(
                        valor = estado.codigo,
                        onCambio = { onEvento(RecuperarEvento.CodigoCambiado(it)) },
                        etiqueta = stringResource(R.string.campo_codigo),
                        icono = R.drawable.ic_lock,
                        error = estado.errorCodigo,
                        habilitado = habilitado,
                        tipoTeclado = KeyboardType.NumberPassword,
                        accionIme = ImeAction.Done,
                        onAccionIme = { onEvento(RecuperarEvento.ValidarCodigo) },
                        maxCaracteres = 6,
                        tipoAutocompletado = ContentType.SmsOtpCode,
                    )
                    estado.error?.let { Mensaje(it) }
                    BotonPrimario(
                        texto = stringResource(R.string.recuperar_validar),
                        onClick = {
                            focus.clearFocus()
                            onEvento(RecuperarEvento.ValidarCodigo)
                        },
                        cargando = estado.cargando,
                    )
                    BotonTexto(
                        texto = stringResource(R.string.recuperar_reenviar),
                        onClick = { onEvento(RecuperarEvento.EnviarCodigo) },
                        habilitado = habilitado,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }

                PasoRecuperacion.CONTRASENA -> {
                    EncabezadoAuth(
                        titulo = stringResource(R.string.recuperar_titulo),
                        descripcion = stringResource(R.string.recuperar_paso_contrasena),
                    )
                    CampoContrasena(
                        valor = estado.contrasena,
                        onCambio = { onEvento(RecuperarEvento.ContrasenaCambiada(it)) },
                        etiqueta = stringResource(R.string.campo_nueva_contrasena),
                        error = estado.errorContrasena,
                        habilitado = habilitado,
                        accionIme = ImeAction.Next,
                        esNueva = true,
                    )
                    CampoContrasena(
                        valor = estado.confirmacion,
                        onCambio = { onEvento(RecuperarEvento.ConfirmacionCambiada(it)) },
                        etiqueta = stringResource(R.string.campo_confirmar_contrasena),
                        error = estado.errorConfirmacion,
                        habilitado = habilitado,
                        esNueva = true,
                        onAccionIme = { onEvento(RecuperarEvento.Guardar) },
                    )
                    estado.error?.let { Mensaje(it) }
                    BotonPrimario(
                        texto = stringResource(R.string.recuperar_guardar),
                        onClick = {
                            focus.clearFocus()
                            onEvento(RecuperarEvento.Guardar)
                        },
                        cargando = estado.cargando,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RecuperarCodigoPreview() {
    RutasTheme {
        RecuperarScreen(
            estado = RecuperarUiState(paso = PasoRecuperacion.CODIGO, codigoDepuracion = "123456"),
            onEvento = {},
        )
    }
}
