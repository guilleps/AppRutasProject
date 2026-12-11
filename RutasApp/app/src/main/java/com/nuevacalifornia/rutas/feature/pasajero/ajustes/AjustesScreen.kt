package com.nuevacalifornia.rutas.feature.pasajero.ajustes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuevacalifornia.rutas.BuildConfig
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.designsystem.componentes.BotonPrimario
import com.nuevacalifornia.rutas.core.designsystem.componentes.DialogoConfirmacion
import com.nuevacalifornia.rutas.core.designsystem.theme.RutasTheme
import com.nuevacalifornia.rutas.domain.model.Rol
import com.nuevacalifornia.rutas.domain.model.Usuario

@Composable
fun AjustesRoute(modifier: Modifier = Modifier, viewModel: AjustesViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    AjustesScreen(estado = estado, onEvento = viewModel::onEvento, modifier = modifier)
}

@Composable
fun AjustesScreen(
    estado: AjustesUiState,
    onEvento: (AjustesEvento) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.ajustes_cuenta), style = MaterialTheme.typography.titleMedium)
        estado.usuario?.let { usuario ->
            Card(Modifier.fillMaxWidth()) {
                ListItem(
                    supportingContent = { Text(usuario.correo) },
                    leadingContent = { Icon(painterResource(R.drawable.ic_person), contentDescription = null) },
                ) {
                    Text(usuario.nombreCompleto)
                }
            }
        }
        BotonPrimario(
            texto = stringResource(R.string.accion_cerrar_sesion),
            onClick = { onEvento(AjustesEvento.PedirCerrarSesion) },
        )
        Text(
            stringResource(R.string.ajustes_version, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (estado.confirmandoCierre) {
        DialogoConfirmacion(
            titulo = stringResource(R.string.cerrar_sesion_titulo),
            mensaje = stringResource(R.string.cerrar_sesion_mensaje),
            textoConfirmar = stringResource(R.string.accion_cerrar_sesion),
            onConfirmar = { onEvento(AjustesEvento.ConfirmarCerrarSesion) },
            onDescartar = { onEvento(AjustesEvento.CancelarCerrarSesion) },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AjustesPreview() {
    RutasTheme {
        AjustesScreen(
            estado = AjustesUiState(
                usuario = Usuario(1, "María", "López", "maria@demo.pe", "900000002", Rol.PASAJERO, null),
            ),
            onEvento = {},
        )
    }
}
