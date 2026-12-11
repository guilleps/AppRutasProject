package com.nuevacalifornia.rutas.feature.admin.tarifas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.designsystem.componentes.CampoTexto
import com.nuevacalifornia.rutas.core.designsystem.componentes.FormularioGestion
import com.nuevacalifornia.rutas.core.designsystem.componentes.SelectorDesplegable
import com.nuevacalifornia.rutas.core.ui.formulario.FormularioUiState
import com.nuevacalifornia.rutas.domain.model.TipoTarifa
import com.nuevacalifornia.rutas.domain.validacion.Validaciones
import com.nuevacalifornia.rutas.feature.admin.TarifaFormKey
import com.nuevacalifornia.rutas.feature.admin.comun.EfectosFormulario
import com.nuevacalifornia.rutas.feature.admin.comun.etiqueta

@Composable
fun TarifaFormRoute(clave: TarifaFormKey, onCerrar: () -> Unit) {
    val viewModel = hiltViewModel<TarifaFormViewModel, TarifaFormViewModel.Factory>(
        creationCallback = { it.create(clave.id, clave.rutaId) },
    )
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val opciones by viewModel.opciones.collectAsStateWithLifecycle()
    EfectosFormulario(viewModel.efectos, onCerrar)
    TarifaFormScreen(
        estado = estado,
        opciones = opciones,
        onEvento = viewModel::onEvento,
        onGuardar = viewModel::guardar,
        onReiniciar = viewModel::reiniciar,
        onAtras = onCerrar,
    )
}

@Composable
fun TarifaFormScreen(
    estado: FormularioUiState<TarifaDatos, CampoTarifa>,
    opciones: TarifaOpciones,
    onEvento: (TarifaEvento) -> Unit,
    onGuardar: () -> Unit,
    onReiniciar: () -> Unit,
    onAtras: () -> Unit,
) {
    val datos = estado.datos
    val habilitado = !estado.guardando
    val etiquetasTipo = TipoTarifa.entries.associateWith { tipo ->
        val nombre = stringResource(tipo.etiqueta)
        if (tipo in opciones.tiposOcupados) stringResource(R.string.tarifa_tipo_ocupado, nombre) else nombre
    }

    FormularioGestion(
        titulo = stringResource(if (estado.esEdicion) R.string.tarifa_form_editar else R.string.tarifa_form_nueva),
        esEdicion = estado.esEdicion,
        cargando = estado.cargando,
        guardando = estado.guardando,
        error = estado.error,
        onAtras = onAtras,
        onGuardar = onGuardar,
        onReiniciar = onReiniciar,
    ) {
        SelectorDesplegable(
            etiqueta = stringResource(R.string.campo_ruta),
            opciones = opciones.rutas,
            seleccion = opciones.rutas.firstOrNull { it.id == datos.rutaId },
            textoDe = { "${it.letra} — ${it.nombre}" },
            onSeleccion = { onEvento(TarifaEvento.Ruta(it.id)) },
            error = estado.errorDe(CampoTarifa.RUTA),
            habilitado = habilitado,
            textoSinOpciones = stringResource(R.string.sin_rutas),
        )
        SelectorDesplegable(
            etiqueta = stringResource(R.string.campo_tipo_tarifa),
            opciones = TipoTarifa.entries,
            seleccion = datos.tipo,
            textoDe = { etiquetasTipo.getValue(it) },
            onSeleccion = { onEvento(TarifaEvento.Tipo(it)) },
            error = estado.errorDe(CampoTarifa.TIPO),
            habilitado = habilitado,
        )
        CampoTexto(
            valor = datos.precio,
            onCambio = { onEvento(TarifaEvento.Precio(it)) },
            etiqueta = stringResource(R.string.campo_precio),
            icono = R.drawable.ic_receipt_long,
            error = estado.errorDe(CampoTarifa.PRECIO),
            habilitado = habilitado,
            tipoTeclado = KeyboardType.Decimal,
            maxCaracteres = 6,
        )
        CampoTexto(
            valor = datos.descripcion,
            onCambio = { onEvento(TarifaEvento.Descripcion(it)) },
            etiqueta = stringResource(R.string.campo_descripcion),
            error = estado.errorDe(CampoTarifa.DESCRIPCION),
            habilitado = habilitado,
            maxCaracteres = Validaciones.LONGITUD_MAXIMA_DESCRIPCION,
        )
        CampoTexto(
            valor = datos.restriccion,
            onCambio = { onEvento(TarifaEvento.Restriccion(it)) },
            etiqueta = stringResource(R.string.campo_restriccion),
            error = estado.errorDe(CampoTarifa.RESTRICCION),
            habilitado = habilitado,
            maxCaracteres = Validaciones.LONGITUD_MAXIMA_DESCRIPCION,
        )
    }
}
