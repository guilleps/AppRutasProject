package com.nuevacalifornia.rutas.feature.admin.horarios

import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.designsystem.componentes.CampoHora
import com.nuevacalifornia.rutas.core.designsystem.componentes.CampoTexto
import com.nuevacalifornia.rutas.core.designsystem.componentes.FormularioGestion
import com.nuevacalifornia.rutas.core.designsystem.componentes.ItemGestion
import com.nuevacalifornia.rutas.core.designsystem.componentes.ListaGestion
import com.nuevacalifornia.rutas.core.designsystem.componentes.SelectorDesplegable
import com.nuevacalifornia.rutas.core.designsystem.componentes.aTextoHora
import com.nuevacalifornia.rutas.core.ui.formulario.FormularioUiState
import com.nuevacalifornia.rutas.domain.model.Ruta
import com.nuevacalifornia.rutas.feature.admin.comun.DialogoEliminar
import com.nuevacalifornia.rutas.feature.admin.comun.EfectosFormulario
import com.nuevacalifornia.rutas.feature.admin.comun.MensajesLista

@Composable
fun HorariosRoute(
    onAtras: () -> Unit,
    onAgregar: () -> Unit,
    onEditar: (Long) -> Unit,
    viewModel: HorariosViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    MensajesLista(viewModel.mensajes)
    ListaGestion(
        titulo = stringResource(R.string.horarios_titulo),
        textoAgregar = stringResource(R.string.horarios_agregar),
        onAtras = onAtras,
        onAgregar = onAgregar,
        cargando = estado.cargando,
        vacio = estado.horarios.isEmpty(),
        mensajeVacio = stringResource(R.string.horarios_vacio),
    ) {
        items(estado.horarios, key = { it.horario.id }) { item ->
            val h = item.horario
            ItemGestion(
                titulo = "${stringResource(R.string.campo_ruta)} ${item.letraRuta} · ${item.nombreRuta}",
                subtitulo = stringResource(
                    R.string.horario_item_detalle,
                    h.horaPrimerBus.aTextoHora(),
                    h.horaUltimoBus.aTextoHora(),
                    h.frecuenciaMinutos,
                ),
                onEditar = { onEditar(h.id) },
                onEliminar = { viewModel.pedirEliminar(item) },
            )
        }
    }

    estado.aEliminar?.let { item ->
        DialogoEliminar(
            objeto = stringResource(R.string.horario_eliminar_objeto, item.letraRuta),
            detalle = stringResource(R.string.horario_eliminar_mensaje),
            onConfirmar = viewModel::confirmarEliminar,
            onCancelar = viewModel::cancelarEliminar,
        )
    }
}

@Composable
fun HorarioFormRoute(id: Long?, onCerrar: () -> Unit) {
    val viewModel = hiltViewModel<HorarioFormViewModel, HorarioFormViewModel.Factory>(
        creationCallback = { it.create(id) },
    )
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val rutas by viewModel.rutasDisponibles.collectAsStateWithLifecycle()
    EfectosFormulario(viewModel.efectos, onCerrar)
    HorarioFormScreen(
        estado = estado,
        rutas = rutas,
        onEvento = viewModel::onEvento,
        onGuardar = viewModel::guardar,
        onReiniciar = viewModel::reiniciar,
        onAtras = onCerrar,
    )
}

@Composable
fun HorarioFormScreen(
    estado: FormularioUiState<HorarioDatos, CampoHorario>,
    rutas: List<Ruta>,
    onEvento: (HorarioEvento) -> Unit,
    onGuardar: () -> Unit,
    onReiniciar: () -> Unit,
    onAtras: () -> Unit,
) {
    val datos = estado.datos
    val habilitado = !estado.guardando
    FormularioGestion(
        titulo = stringResource(if (estado.esEdicion) R.string.horario_form_editar else R.string.horario_form_nuevo),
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
            opciones = rutas,
            seleccion = rutas.firstOrNull { it.id == datos.rutaId },
            textoDe = { "${it.letra} — ${it.nombre}" },
            onSeleccion = { onEvento(HorarioEvento.Ruta(it.id)) },
            error = estado.errorDe(CampoHorario.RUTA),
            habilitado = habilitado,
            textoSinOpciones = stringResource(R.string.horario_sin_rutas),
        )
        CampoHora(
            etiqueta = stringResource(R.string.campo_primer_bus),
            hora = datos.primerBus,
            onHora = { onEvento(HorarioEvento.PrimerBus(it)) },
            error = estado.errorDe(CampoHorario.PRIMER_BUS),
            habilitado = habilitado,
        )
        CampoHora(
            etiqueta = stringResource(R.string.campo_ultimo_bus),
            hora = datos.ultimoBus,
            onHora = { onEvento(HorarioEvento.UltimoBus(it)) },
            error = estado.errorDe(CampoHorario.ULTIMO_BUS),
            habilitado = habilitado,
        )
        CampoTexto(
            valor = datos.frecuencia,
            onCambio = { onEvento(HorarioEvento.Frecuencia(it)) },
            etiqueta = stringResource(R.string.campo_frecuencia),
            icono = R.drawable.ic_schedule,
            error = estado.errorDe(CampoHorario.FRECUENCIA),
            habilitado = habilitado,
            tipoTeclado = KeyboardType.Number,
            maxCaracteres = 3,
        )
    }
}
