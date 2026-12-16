package com.nuevacalifornia.rutas.feature.admin.tarifas

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.designsystem.componentes.FiltroRutas
import com.nuevacalifornia.rutas.core.designsystem.componentes.ItemGestion
import com.nuevacalifornia.rutas.core.designsystem.componentes.ListaGestion
import com.nuevacalifornia.rutas.domain.validacion.Montos
import com.nuevacalifornia.rutas.feature.admin.comun.DialogoEliminar
import com.nuevacalifornia.rutas.core.ui.formulario.MensajesLista
import com.nuevacalifornia.rutas.core.ui.etiqueta

@Composable
fun TarifasRoute(
    onAtras: () -> Unit,
    onAgregar: (rutaId: Long?) -> Unit,
    onEditar: (id: Long) -> Unit,
    viewModel: TarifasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    MensajesLista(viewModel.mensajes)
    TarifasScreen(
        estado = estado,
        onAtras = onAtras,
        onAgregar = { onAgregar(estado.filtroRutaId) },
        onEditar = onEditar,
        onFiltrar = viewModel::filtrar,
        onEliminar = viewModel::pedirEliminar,
        onConfirmarEliminar = viewModel::confirmarEliminar,
        onCancelarEliminar = viewModel::cancelarEliminar,
    )
}

@Composable
fun TarifasScreen(
    estado: TarifasUiState,
    onAtras: () -> Unit,
    onAgregar: () -> Unit,
    onEditar: (Long) -> Unit,
    onFiltrar: (Long?) -> Unit,
    onEliminar: (TarifaItem) -> Unit,
    onConfirmarEliminar: () -> Unit,
    onCancelarEliminar: () -> Unit,
) {
    ListaGestion(
        titulo = stringResource(R.string.tarifas_titulo),
        textoAgregar = stringResource(R.string.tarifas_agregar),
        onAtras = onAtras,
        onAgregar = onAgregar,
        cargando = estado.cargando,
        vacio = estado.tarifas.isEmpty(),
        mensajeVacio = stringResource(R.string.tarifas_vacio),
        cabecera = {
            // Filtro por ruta (D11): cada ruta tiene su propio tarifario.
            FiltroRutas(
                rutas = estado.rutas,
                seleccion = estado.filtroRutaId,
                onSeleccion = onFiltrar,
                textoTodas = stringResource(R.string.tarifas_filtro_todas),
            )
        },
    ) {
        items(estado.tarifas, key = { it.tarifa.id }) { item ->
            val tarifa = item.tarifa
            ItemGestion(
                titulo = stringResource(R.string.tarifa_item_titulo, item.letraRuta, stringResource(tarifa.tipo.etiqueta)),
                subtitulo = stringResource(R.string.precio_formato, Montos.aTexto(tarifa.precioCentimos)) +
                    " · " + tarifa.descripcion,
                detalle = tarifa.restriccion,
                onEditar = { onEditar(tarifa.id) },
                onEliminar = { onEliminar(item) },
            )
        }
    }

    estado.aEliminar?.let { item ->
        DialogoEliminar(
            objeto = stringResource(R.string.tarifa_eliminar_objeto, stringResource(item.tarifa.tipo.etiqueta), item.letraRuta),
            detalle = stringResource(R.string.eliminar_mensaje_simple),
            onConfirmar = onConfirmarEliminar,
            onCancelar = onCancelarEliminar,
        )
    }
}
