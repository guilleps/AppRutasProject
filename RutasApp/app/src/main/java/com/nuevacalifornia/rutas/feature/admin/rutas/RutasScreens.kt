package com.nuevacalifornia.rutas.feature.admin.rutas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuevacalifornia.rutas.BuildConfig
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.designsystem.componentes.CampoTexto
import com.nuevacalifornia.rutas.core.designsystem.componentes.FormularioGestion
import com.nuevacalifornia.rutas.core.designsystem.componentes.ItemGestion
import com.nuevacalifornia.rutas.core.designsystem.componentes.ListaGestion
import com.nuevacalifornia.rutas.core.designsystem.componentes.Mensaje
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.core.ui.formulario.FormularioUiState
import com.nuevacalifornia.rutas.domain.model.Sentido
import com.nuevacalifornia.rutas.feature.admin.comun.DialogoEliminar
import com.nuevacalifornia.rutas.feature.admin.comun.EfectosFormulario
import com.nuevacalifornia.rutas.feature.admin.comun.MensajesLista

/** "#2E7D32" → Color. Si el texto no es válido devuelve gris (nunca falla en la UI). */
fun colorDeHex(hex: String?): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(Color.Gray)

@Composable
fun InsigniaRuta(letra: String, colorHex: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(colorDeHex(colorHex)),
        contentAlignment = Alignment.Center,
    ) {
        Text(letra, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun RutasRoute(
    onAtras: () -> Unit,
    onAgregar: () -> Unit,
    onEditar: (Long) -> Unit,
    viewModel: RutasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    MensajesLista(viewModel.mensajes)
    ListaGestion(
        titulo = stringResource(R.string.rutas_titulo),
        textoAgregar = stringResource(R.string.rutas_agregar),
        onAtras = onAtras,
        onAgregar = onAgregar,
        cargando = estado.cargando,
        vacio = estado.rutas.isEmpty(),
        mensajeVacio = stringResource(R.string.rutas_vacio),
    ) {
        items(estado.rutas, key = { it.ruta.id }) { item ->
            val ruta = item.ruta
            ItemGestion(
                titulo = ruta.nombre,
                subtitulo = stringResource(R.string.ruta_item_detalle, ruta.recorridoIda.size, ruta.recorridoVuelta.size),
                inicio = { InsigniaRuta(ruta.letra, ruta.colorHex) },
                onEditar = { onEditar(ruta.id) },
                onEliminar = { viewModel.pedirEliminar(item) },
            )
        }
    }

    estado.aEliminar?.let { item ->
        DialogoEliminar(
            objeto = stringResource(R.string.ruta_eliminar_objeto, item.ruta.letra),
            detalle = stringResource(
                if (item.tieneHorario) R.string.ruta_eliminar_mensaje_con_horario else R.string.ruta_eliminar_mensaje,
                item.tarifas,
                item.comentarios,
                item.unidades,
            ),
            onConfirmar = viewModel::confirmarEliminar,
            onCancelar = viewModel::cancelarEliminar,
        )
    }
}

@Composable
fun RutaFormRoute(id: Long?, onCerrar: () -> Unit) {
    val viewModel = hiltViewModel<RutaFormViewModel, RutaFormViewModel.Factory>(
        creationCallback = { it.create(id) },
    )
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val sentido by viewModel.sentido.collectAsStateWithLifecycle()
    EfectosFormulario(viewModel.efectos, onCerrar)
    RutaFormScreen(
        estado = estado,
        sentido = sentido,
        // Sin clave el SDK de Maps cierra la app al iniciar el mapa, así que ni se intenta.
        mapaDisponible = BuildConfig.MAPS_API_KEY.isNotBlank(),
        onEvento = viewModel::onEvento,
        onGuardar = viewModel::guardar,
        onReiniciar = viewModel::reiniciar,
        onAtras = onCerrar,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RutaFormScreen(
    estado: FormularioUiState<RutaDatos, CampoRuta>,
    sentido: Sentido,
    mapaDisponible: Boolean,
    onEvento: (RutaEvento) -> Unit,
    onGuardar: () -> Unit,
    onReiniciar: () -> Unit,
    onAtras: () -> Unit,
) {
    val datos = estado.datos
    val habilitado = !estado.guardando
    var tocandoMapa by remember { mutableStateOf(false) }

    FormularioGestion(
        titulo = stringResource(if (estado.esEdicion) R.string.ruta_form_editar else R.string.ruta_form_nueva),
        esEdicion = estado.esEdicion,
        cargando = estado.cargando,
        guardando = estado.guardando,
        error = estado.error,
        onAtras = onAtras,
        onGuardar = onGuardar,
        onReiniciar = onReiniciar,
        desplazable = !tocandoMapa,
    ) {
        CampoTexto(
            valor = datos.letra,
            onCambio = { onEvento(RutaEvento.Letra(it)) },
            etiqueta = stringResource(R.string.campo_letra),
            icono = R.drawable.ic_alt_route,
            error = estado.errorDe(CampoRuta.LETRA),
            habilitado = habilitado,
            maxCaracteres = 2,
        )
        CampoTexto(
            valor = datos.nombre,
            onCambio = { onEvento(RutaEvento.Nombre(it)) },
            etiqueta = stringResource(R.string.campo_nombre_ruta),
            error = estado.errorDe(CampoRuta.NOMBRE),
            habilitado = habilitado,
        )

        Text(stringResource(R.string.campo_color), style = MaterialTheme.typography.titleSmall)
        SelectorColor(seleccion = datos.color, onColor = { onEvento(RutaEvento.Color(it)) }, habilitado = habilitado)
        estado.errorDe(CampoRuta.COLOR)?.let { TextoError(it) }

        SingleChoiceSegmentedButtonRow {
            Sentido.entries.forEachIndexed { indice, opcion ->
                SegmentedButton(
                    selected = sentido == opcion,
                    onClick = { onEvento(RutaEvento.CambiarSentido(opcion)) },
                    shape = SegmentedButtonDefaults.itemShape(indice, Sentido.entries.size),
                ) { Text(stringResource(opcion.etiqueta)) }
            }
        }

        if (mapaDisponible) {
            Text(stringResource(R.string.ruta_ayuda_mapa), style = MaterialTheme.typography.bodySmall)
            MapaRecorrido(
                datos = datos,
                sentido = sentido,
                habilitado = habilitado,
                onTocarMapa = { onEvento(RutaEvento.AgregarPunto(it)) },
                onArrastrando = { tocandoMapa = it },
            )
        } else {
            Mensaje(UiText.de(R.string.ruta_mapa_sin_clave), esError = false)
        }

        Text(
            stringResource(R.string.ruta_puntos, stringResource(sentido.etiqueta), datos.puntos(sentido).size),
            style = MaterialTheme.typography.bodyMedium,
        )
        estado.errorDe(CampoRuta.IDA)?.let { TextoError(it, prefijo = stringResource(R.string.ruta_sentido_ida)) }
        estado.errorDe(CampoRuta.VUELTA)?.let { TextoError(it, prefijo = stringResource(R.string.ruta_sentido_vuelta)) }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val hayPuntos = datos.puntos(sentido).isNotEmpty()
            OutlinedButton(onClick = { onEvento(RutaEvento.DeshacerPunto) }, enabled = habilitado && hayPuntos) {
                Text(stringResource(R.string.ruta_deshacer))
            }
            OutlinedButton(onClick = { onEvento(RutaEvento.VaciarPuntos) }, enabled = habilitado && hayPuntos) {
                Text(stringResource(R.string.ruta_vaciar_puntos))
            }
            if (sentido == Sentido.VUELTA) {
                OutlinedButton(
                    onClick = { onEvento(RutaEvento.VueltaIgualIdaInvertida) },
                    enabled = habilitado && datos.ida.isNotEmpty(),
                ) { Text(stringResource(R.string.ruta_copiar_ida)) }
            }
        }
    }
}

private val Sentido.etiqueta: Int
    get() = if (this == Sentido.IDA) R.string.ruta_sentido_ida else R.string.ruta_sentido_vuelta

@Composable
private fun TextoError(texto: UiText, prefijo: String? = null) {
    Text(
        text = listOfNotNull(prefijo, texto.asString()).joinToString(": "),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectorColor(seleccion: String?, onColor: (String) -> Unit, habilitado: Boolean) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PALETA_RUTAS.forEach { hex ->
            val elegido = hex.equals(seleccion, ignoreCase = true)
            val descripcion = stringResource(if (elegido) R.string.color_seleccionado else R.string.color_opcion, hex)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colorDeHex(hex))
                    .border(
                        width = if (elegido) 4.dp else 0.dp,
                        color = MaterialTheme.colorScheme.onSurface,
                        shape = CircleShape,
                    )
                    .selectable(selected = elegido, enabled = habilitado, role = Role.RadioButton) { onColor(hex) }
                    .semantics { contentDescription = descripcion },
            )
        }
    }
}
