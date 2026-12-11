package com.nuevacalifornia.rutas.feature.auth.registro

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
import com.nuevacalifornia.rutas.feature.auth.componentes.EncabezadoAuth
import com.nuevacalifornia.rutas.feature.auth.componentes.FormularioAuth

@Composable
fun RegistroRoute(
    onAtras: () -> Unit,
    onRegistrado: (correo: String) -> Unit,
    viewModel: RegistroViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    RecolectarEfectos(viewModel.efectos) { efecto ->
        when (efecto) {
            is RegistroEfecto.Registrado -> onRegistrado(efecto.correo)
        }
    }
    RegistroScreen(estado = estado, onEvento = viewModel::onEvento, onAtras = onAtras)
}

@Composable
fun RegistroScreen(
    estado: RegistroUiState,
    onEvento: (RegistroEvento) -> Unit,
    onAtras: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    val habilitado = !estado.cargando
    Scaffold(
        modifier = modifier,
        topBar = { RutasTopBar(titulo = stringResource(R.string.registro_titulo), onAtras = onAtras) },
    ) { padding ->
        FormularioAuth(Modifier.padding(padding)) {
            EncabezadoAuth(
                titulo = stringResource(R.string.registro_titulo),
                descripcion = stringResource(R.string.registro_descripcion),
            )
            CampoTexto(
                valor = estado.nombre,
                onCambio = { onEvento(RegistroEvento.NombreCambiado(it)) },
                etiqueta = stringResource(R.string.campo_nombre),
                icono = R.drawable.ic_person,
                error = estado.errorNombre,
                habilitado = habilitado,
                maxCaracteres = 50,
                tipoAutocompletado = ContentType.PersonFirstName,
            )
            CampoTexto(
                valor = estado.apellido,
                onCambio = { onEvento(RegistroEvento.ApellidoCambiado(it)) },
                etiqueta = stringResource(R.string.campo_apellido),
                icono = R.drawable.ic_person,
                error = estado.errorApellido,
                habilitado = habilitado,
                maxCaracteres = 50,
                tipoAutocompletado = ContentType.PersonLastName,
            )
            CampoTexto(
                valor = estado.correo,
                onCambio = { onEvento(RegistroEvento.CorreoCambiado(it)) },
                etiqueta = stringResource(R.string.campo_correo),
                icono = R.drawable.ic_email,
                error = estado.errorCorreo,
                habilitado = habilitado,
                tipoTeclado = KeyboardType.Email,
                maxCaracteres = 254,
                tipoAutocompletado = ContentType.EmailAddress,
            )
            CampoTexto(
                valor = estado.celular,
                onCambio = { onEvento(RegistroEvento.CelularCambiado(it)) },
                etiqueta = stringResource(R.string.campo_celular),
                icono = R.drawable.ic_phone,
                error = estado.errorCelular,
                habilitado = habilitado,
                tipoTeclado = KeyboardType.Phone,
                maxCaracteres = 9,
                tipoAutocompletado = ContentType.PhoneNumber,
            )
            CampoContrasena(
                valor = estado.contrasena,
                onCambio = { onEvento(RegistroEvento.ContrasenaCambiada(it)) },
                etiqueta = stringResource(R.string.campo_contrasena),
                error = estado.errorContrasena,
                habilitado = habilitado,
                accionIme = ImeAction.Next,
                esNueva = true,
            )
            CampoContrasena(
                valor = estado.confirmacion,
                onCambio = { onEvento(RegistroEvento.ConfirmacionCambiada(it)) },
                etiqueta = stringResource(R.string.campo_confirmar_contrasena),
                error = estado.errorConfirmacion,
                habilitado = habilitado,
                esNueva = true,
                onAccionIme = {
                    focus.clearFocus()
                    onEvento(RegistroEvento.Registrar)
                },
            )
            estado.error?.let { Mensaje(it) }
            BotonPrimario(
                texto = stringResource(R.string.registro_boton),
                onClick = {
                    focus.clearFocus()
                    onEvento(RegistroEvento.Registrar)
                },
                cargando = estado.cargando,
            )
            BotonTexto(
                texto = stringResource(R.string.registro_ya_tengo_cuenta),
                onClick = onAtras,
                habilitado = habilitado,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RegistroPreview() {
    RutasTheme { RegistroScreen(estado = RegistroUiState(), onEvento = {}, onAtras = {}) }
}
