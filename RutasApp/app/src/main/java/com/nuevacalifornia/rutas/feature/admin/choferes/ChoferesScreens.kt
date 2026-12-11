package com.nuevacalifornia.rutas.feature.admin.choferes

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.autofill.ContentType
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
import com.nuevacalifornia.rutas.domain.validacion.Validaciones
import com.nuevacalifornia.rutas.feature.admin.comun.DialogoEliminar
import com.nuevacalifornia.rutas.feature.admin.comun.EfectosFormulario
import com.nuevacalifornia.rutas.feature.admin.comun.MensajesLista

@Composable
fun ChoferesRoute(
    onAtras: () -> Unit,
    onAgregar: () -> Unit,
    onEditar: (Long) -> Unit,
    viewModel: ChoferesViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    MensajesLista(viewModel.mensajes)
    ChoferesScreen(
        estado = estado,
        onAtras = onAtras,
        onAgregar = onAgregar,
        onEditar = onEditar,
        onBuscar = viewModel::buscar,
        onEliminar = viewModel::pedirEliminar,
        onConfirmarEliminar = viewModel::confirmarEliminar,
        onCancelarEliminar = viewModel::cancelarEliminar,
    )
}

@Composable
fun ChoferesScreen(
    estado: ChoferesUiState,
    onAtras: () -> Unit,
    onAgregar: () -> Unit,
    onEditar: (Long) -> Unit,
    onBuscar: (String) -> Unit,
    onEliminar: (ChoferItem) -> Unit,
    onConfirmarEliminar: () -> Unit,
    onCancelarEliminar: () -> Unit,
) {
    ListaGestion(
        titulo = stringResource(R.string.choferes_titulo),
        textoAgregar = stringResource(R.string.choferes_agregar),
        onAtras = onAtras,
        onAgregar = onAgregar,
        cargando = estado.cargando,
        vacio = estado.choferes.isEmpty(),
        mensajeVacio = stringResource(
            if (estado.busqueda.isEmpty()) R.string.choferes_vacio else R.string.choferes_vacio_busqueda,
        ),
        cabecera = {
            BarraBusqueda(
                valor = estado.busqueda,
                onCambio = onBuscar,
                etiqueta = stringResource(R.string.choferes_buscar),
                soloDigitos = true,
                maxCaracteres = 8,
            )
        },
    ) {
        items(estado.choferes, key = { it.chofer.id }) { item ->
            val chofer = item.chofer
            ItemGestion(
                titulo = "${chofer.apellido}, ${chofer.nombre}",
                subtitulo = stringResource(
                    R.string.chofer_item_detalle, chofer.dni, chofer.numeroLicencia, chofer.categoriaLicencia,
                ),
                detalle = item.numeroUnidad?.let { stringResource(R.string.chofer_con_unidad, it) }
                    ?: stringResource(R.string.chofer_disponible),
                onEditar = { onEditar(chofer.id) },
                onEliminar = { onEliminar(item) },
            )
        }
    }

    estado.aEliminar?.let { item ->
        DialogoEliminar(
            objeto = item.chofer.nombreCompleto,
            detalle = item.numeroUnidad?.let { stringResource(R.string.chofer_eliminar_asignado, it) }
                ?: stringResource(R.string.eliminar_mensaje_simple),
            onConfirmar = onConfirmarEliminar,
            onCancelar = onCancelarEliminar,
        )
    }
}

@Composable
fun ChoferFormRoute(id: Long?, onCerrar: () -> Unit) {
    val viewModel = hiltViewModel<ChoferFormViewModel, ChoferFormViewModel.Factory>(
        creationCallback = { it.create(id) },
    )
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    EfectosFormulario(viewModel.efectos, onCerrar)
    ChoferFormScreen(
        estado = estado,
        onEvento = viewModel::onEvento,
        onGuardar = viewModel::guardar,
        onReiniciar = viewModel::reiniciar,
        onAtras = onCerrar,
    )
}

@Composable
fun ChoferFormScreen(
    estado: FormularioUiState<ChoferDatos, CampoChofer>,
    onEvento: (ChoferEvento) -> Unit,
    onGuardar: () -> Unit,
    onReiniciar: () -> Unit,
    onAtras: () -> Unit,
) {
    val datos = estado.datos
    val habilitado = !estado.guardando
    FormularioGestion(
        titulo = stringResource(if (estado.esEdicion) R.string.chofer_form_editar else R.string.chofer_form_nuevo),
        esEdicion = estado.esEdicion,
        cargando = estado.cargando,
        guardando = estado.guardando,
        error = estado.error,
        onAtras = onAtras,
        onGuardar = onGuardar,
        onReiniciar = onReiniciar,
    ) {
        CampoTexto(
            valor = datos.nombre,
            onCambio = { onEvento(ChoferEvento.Nombre(it)) },
            etiqueta = stringResource(R.string.campo_nombre),
            icono = R.drawable.ic_person,
            error = estado.errorDe(CampoChofer.NOMBRE),
            habilitado = habilitado,
            maxCaracteres = 50,
            tipoAutocompletado = ContentType.PersonFirstName,
        )
        CampoTexto(
            valor = datos.apellido,
            onCambio = { onEvento(ChoferEvento.Apellido(it)) },
            etiqueta = stringResource(R.string.campo_apellido),
            icono = R.drawable.ic_person,
            error = estado.errorDe(CampoChofer.APELLIDO),
            habilitado = habilitado,
            maxCaracteres = 50,
            tipoAutocompletado = ContentType.PersonLastName,
        )
        CampoTexto(
            valor = datos.dni,
            onCambio = { onEvento(ChoferEvento.Dni(it)) },
            etiqueta = stringResource(R.string.campo_dni),
            icono = R.drawable.ic_badge,
            error = estado.errorDe(CampoChofer.DNI),
            habilitado = habilitado,
            tipoTeclado = KeyboardType.Number,
            maxCaracteres = 8,
        )
        CampoTexto(
            valor = datos.licencia,
            onCambio = { onEvento(ChoferEvento.Licencia(it)) },
            etiqueta = stringResource(R.string.campo_licencia),
            icono = R.drawable.ic_badge,
            error = estado.errorDe(CampoChofer.LICENCIA),
            habilitado = habilitado,
            maxCaracteres = 9,
        )
        SelectorDesplegable(
            etiqueta = stringResource(R.string.campo_categoria),
            opciones = Validaciones.CATEGORIAS_LICENCIA,
            seleccion = datos.categoria,
            textoDe = { it },
            onSeleccion = { onEvento(ChoferEvento.Categoria(it)) },
            error = estado.errorDe(CampoChofer.CATEGORIA),
            habilitado = habilitado,
        )
    }
}
