package com.nuevacalifornia.rutas.feature.admin.gestionar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.designsystem.componentes.DialogoConfirmacion
import com.nuevacalifornia.rutas.core.designsystem.componentes.RutasTopBar
import com.nuevacalifornia.rutas.core.designsystem.theme.RutasTheme
import com.nuevacalifornia.rutas.feature.admin.SeccionAdmin

@Composable
fun GestionarRoute(
    onAbrirSeccion: (SeccionAdmin) -> Unit,
    viewModel: GestionarViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    GestionarScreen(estado = estado, onEvento = viewModel::onEvento, onAbrirSeccion = onAbrirSeccion)
}

/** Menú del administrador: "Bienvenido" y la cuadrícula GESTIONAR de las apps anteriores. */
@Composable
fun GestionarScreen(
    estado: GestionarUiState,
    onEvento: (GestionarEvento) -> Unit,
    onAbrirSeccion: (SeccionAdmin) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            RutasTopBar(
                titulo = stringResource(R.string.app_name),
                acciones = {
                    IconButton(onClick = { onEvento(GestionarEvento.PedirCerrarSesion) }) {
                        Icon(
                            painterResource(R.drawable.ic_logout),
                            contentDescription = stringResource(R.string.accion_cerrar_sesion),
                        )
                    }
                },
            )
        },
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 150.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = estado.nombreAdmin?.let { stringResource(R.string.admin_bienvenida, it) }
                            ?: stringResource(R.string.admin_bienvenida_sin_nombre),
                        style = MaterialTheme.typography.headlineMedium,
                        color = RutasTheme.marca.tituloVerde,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(R.string.admin_gestionar),
                        style = MaterialTheme.typography.titleMedium,
                        color = RutasTheme.marca.enlace,
                    )
                }
            }
            items(SeccionAdmin.entries, key = { it.name }) { seccion ->
                TarjetaSeccion(seccion = seccion, onClick = { onAbrirSeccion(seccion) })
            }
        }
    }

    if (estado.confirmandoCierre) {
        DialogoConfirmacion(
            titulo = stringResource(R.string.cerrar_sesion_titulo),
            mensaje = stringResource(R.string.cerrar_sesion_mensaje),
            textoConfirmar = stringResource(R.string.accion_cerrar_sesion),
            onConfirmar = { onEvento(GestionarEvento.ConfirmarCerrarSesion) },
            onDescartar = { onEvento(GestionarEvento.CancelarCerrarSesion) },
        )
    }
}

@Composable
private fun TarjetaSeccion(seccion: SeccionAdmin, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.aspectRatio(1f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                painterResource(seccion.icono),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp),
            )
            Text(
                stringResource(seccion.titulo),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun GestionarPreview() {
    RutasTheme {
        GestionarScreen(estado = GestionarUiState(nombreAdmin = "Admin"), onEvento = {}, onAbrirSeccion = {})
    }
}
