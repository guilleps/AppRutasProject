package com.nuevacalifornia.rutas.feature.admin.unidades

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.designsystem.componentes.BarraBusqueda
import com.nuevacalifornia.rutas.core.designsystem.componentes.CampoTexto
import com.nuevacalifornia.rutas.core.designsystem.componentes.FormularioGestion
import com.nuevacalifornia.rutas.core.designsystem.componentes.ItemGestion
import com.nuevacalifornia.rutas.core.designsystem.componentes.ListaGestion
import com.nuevacalifornia.rutas.core.designsystem.componentes.SelectorDesplegable
import com.nuevacalifornia.rutas.core.ui.formulario.FormularioUiState
import com.nuevacalifornia.rutas.domain.model.Chofer
import com.nuevacalifornia.rutas.feature.admin.comun.DialogoEliminar
import com.nuevacalifornia.rutas.feature.admin.comun.EfectosFormulario
import com.nuevacalifornia.rutas.feature.admin.comun.MensajesLista

@Composable
fun UnidadesRoute(
    onAtras: () -> Unit,
    onAgregar: () -> Unit,
    onEditar: (Long) -> Unit,
    viewModel: UnidadesViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    MensajesLista(viewModel.mensajes)
    ListaGestion(
        titulo = stringResource(R.string.unidades_titulo),
        textoAgregar = stringResource(R.string.unidades_agregar),
        onAtras = onAtras,
        onAgregar = onAgregar,
        cargando = estado.cargando,
        vacio = estado.unidades.isEmpty(),
        mensajeVacio = stringResource(
            if (estado.busqueda.isEmpty()) R.string.unidades_vacio else R.string.unidades_vacio_busqueda,
        ),
        cabecera = {
            BarraBusqueda(
                valor = estado.busqueda,
                onCambio = viewModel::buscar,
                etiqueta = stringResource(R.string.unidades_buscar),
                soloDigitos = true,
                maxCaracteres = 4,
            )
        },
    ) {
        items(estado.unidades, key = { it.unidad.id }) { item ->
            val u = item.unidad
            ItemGestion(
                titulo = stringResource(R.string.unidad_item_titulo, u.numero, u.placa),
                subtitulo = stringResource(
                    R.string.unidad_item_detalle,
                    item.letraRuta?.let { stringResource(R.string.unidad_ruta, it) }
                        ?: stringResource(R.string.unidad_sin_ruta),
                    item.nombreChofer ?: stringResource(R.string.unidad_sin_chofer),
                    u.capacidad,
                ),
                inicio = { Icon(painterResource(R.drawable.ic_directions_bus), contentDescription = null) },
                onEditar = { onEditar(u.id) },
                onEliminar = { viewModel.pedirEliminar(item) },
            )
        }
    }

    estado.aEliminar?.let { item ->
        DialogoEliminar(
            objeto = stringResource(R.string.unidad_eliminar_objeto, item.unidad.numero),
            detalle = stringResource(R.string.unidad_eliminar_mensaje),
            onConfirmar = viewModel::confirmarEliminar,
            onCancelar = viewModel::cancelarEliminar,
        )
    }
}

@Composable
fun UnidadFormRoute(id: Long?, onCerrar: () -> Unit) {
    val viewModel = hiltViewModel<UnidadFormViewModel, UnidadFormViewModel.Factory>(
        creationCallback = { it.create(id) },
    )
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val opciones by viewModel.opciones.collectAsStateWithLifecycle()
    EfectosFormulario(viewModel.efectos, onCerrar)
    UnidadFormScreen(
        estado = estado,
        opciones = opciones,
        onEvento = viewModel::onEvento,
        onGuardar = viewModel::guardar,
        onReiniciar = viewModel::reiniciar,
        onAtras = onCerrar,
    )
}

@Composable
fun UnidadFormScreen(
    estado: FormularioUiState<UnidadDatos, CampoUnidad>,
    opciones: UnidadOpciones,
    onEvento: (UnidadEvento) -> Unit,
    onGuardar: () -> Unit,
    onReiniciar: () -> Unit,
    onAtras: () -> Unit,
) {
    val datos = estado.datos
    val habilitado = !estado.guardando
    FormularioGestion(
        titulo = stringResource(if (estado.esEdicion) R.string.unidad_form_editar else R.string.unidad_form_nueva),
        esEdicion = estado.esEdicion,
        cargando = estado.cargando,
        guardando = estado.guardando,
        error = estado.error,
        onAtras = onAtras,
        onGuardar = onGuardar,
        onReiniciar = onReiniciar,
    ) {
        CampoTexto(
            valor = datos.numero,
            onCambio = { onEvento(UnidadEvento.Numero(it)) },
            etiqueta = stringResource(R.string.campo_numero_unidad),
            icono = R.drawable.ic_directions_bus,
            error = estado.errorDe(CampoUnidad.NUMERO),
            habilitado = habilitado,
            tipoTeclado = KeyboardType.Number,
            maxCaracteres = 4,
        )
        CampoTexto(
            valor = datos.placa,
            onCambio = { onEvento(UnidadEvento.Placa(it)) },
            etiqueta = stringResource(R.string.campo_placa),
            error = estado.errorDe(CampoUnidad.PLACA),
            habilitado = habilitado,
            maxCaracteres = 7,
        )
        CampoTexto(
            valor = datos.capacidad,
            onCambio = { onEvento(UnidadEvento.Capacidad(it)) },
            etiqueta = stringResource(R.string.campo_capacidad),
            icono = R.drawable.ic_person,
            error = estado.errorDe(CampoUnidad.CAPACIDAD),
            habilitado = habilitado,
            tipoTeclado = KeyboardType.Number,
            maxCaracteres = 3,
        )
        SelectorDesplegable(
            etiqueta = stringResource(R.string.campo_ruta),
            opciones = opciones.rutas,
            seleccion = opciones.rutas.firstOrNull { it.id == datos.rutaId },
            textoDe = { "${it.letra} — ${it.nombre}" },
            onSeleccion = { onEvento(UnidadEvento.Ruta(it.id)) },
            error = estado.errorDe(CampoUnidad.RUTA),
            habilitado = habilitado,
            textoSinOpciones = stringResource(R.string.sin_rutas),
        )
        SeccionChofer(
            seleccionado = opciones.choferesDisponibles.firstOrNull { it.id == datos.choferId },
            opciones = opciones,
            error = estado.errorDe(CampoUnidad.CHOFER)?.asString(),
            habilitado = habilitado,
            onEvento = onEvento,
        )
    }
}

/** Conductor asignado o, si no hay, buscador por DNI entre los disponibles (CU 23, pasos 5–7). */
@Composable
private fun SeccionChofer(
    seleccionado: Chofer?,
    opciones: UnidadOpciones,
    error: String?,
    habilitado: Boolean,
    onEvento: (UnidadEvento) -> Unit,
) {
    Text(stringResource(R.string.campo_chofer), style = MaterialTheme.typography.titleSmall)
    if (seleccionado != null) {
        Card(Modifier.fillMaxWidth()) {
            ListItem(
                leadingContent = { Icon(painterResource(R.drawable.ic_badge), contentDescription = null) },
                supportingContent = { Text("DNI ${seleccionado.dni}") },
                trailingContent = {
                    TextButton(onClick = { onEvento(UnidadEvento.QuitarChofer) }, enabled = habilitado) {
                        Text(stringResource(R.string.accion_cambiar))
                    }
                },
            ) { Text(seleccionado.nombreCompleto) }
        }
        return
    }
    BarraBusqueda(
        valor = opciones.busquedaChofer,
        onCambio = { onEvento(UnidadEvento.BuscarChofer(it)) },
        etiqueta = stringResource(R.string.unidad_buscar_chofer),
        soloDigitos = true,
        maxCaracteres = 8,
    )
    when {
        opciones.choferesDisponibles.isEmpty() -> Text(
            stringResource(R.string.unidad_sin_choferes),
            color = MaterialTheme.colorScheme.error,
        )
        opciones.busquedaChofer.isNotEmpty() && opciones.resultadosBusqueda.isEmpty() -> Text(
            stringResource(R.string.choferes_vacio_busqueda),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Column {
        opciones.resultadosBusqueda.forEach { chofer ->
            Card(
                onClick = { onEvento(UnidadEvento.ElegirChofer(chofer.id)) },
                enabled = habilitado,
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                ListItem(supportingContent = { Text("DNI ${chofer.dni}") }) { Text(chofer.nombreCompleto) }
            }
        }
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
}
