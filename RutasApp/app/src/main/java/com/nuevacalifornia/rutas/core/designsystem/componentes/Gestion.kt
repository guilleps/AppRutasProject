package com.nuevacalifornia.rutas.core.designsystem.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.ui.LocalAvisos
import com.nuevacalifornia.rutas.core.ui.UiText

/**
 * Plantilla de las pantallas "Gestionar X" (plan §2.5): barra superior, búsqueda opcional,
 * lista, botón "Agregar" y estado vacío con el mensaje del CU ("No existen X").
 */
@Composable
fun ListaGestion(
    titulo: String,
    textoAgregar: String,
    // Nulo cuando la lista es la raíz de una pestaña (sin flecha de volver).
    onAtras: (() -> Unit)?,
    onAgregar: () -> Unit,
    cargando: Boolean,
    vacio: Boolean,
    mensajeVacio: String,
    modifier: Modifier = Modifier,
    cabecera: (@Composable ColumnScope.() -> Unit)? = null,
    estadoLista: LazyListState = rememberLazyListState(),
    contenido: LazyListScope.() -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = { RutasTopBar(titulo = titulo, onAtras = onAtras) },
        snackbarHost = { SnackbarHost(LocalAvisos.current.host) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAgregar,
                // El texto del FAB extendido no llega al árbol de accesibilidad (se veía como un
                // botón sin nombre); se declara explícito para TalkBack y las pruebas de UI.
                modifier = Modifier.semantics { contentDescription = textoAgregar },
                icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                text = { Text(textoAgregar) },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (cabecera != null) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = cabecera,
                )
            }
            when {
                cargando -> PantallaCargando()
                vacio -> EstadoVacio(titulo = mensajeVacio)
                else -> LazyColumn(
                    state = estadoLista,
                    // Espacio inferior para que el botón flotante no tape el último elemento.
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = contenido,
                )
            }
        }
    }
}

/** Fila de una lista de gestión con acciones Modificar y Eliminar. */
@Composable
fun ItemGestion(
    titulo: String,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    detalle: String? = null,
    inicio: (@Composable () -> Unit)? = null,
) {
    Card(modifier = modifier.fillMaxWidth(), onClick = onEditar) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            inicio?.invoke()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                subtitulo?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                detalle?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onEditar) {
                Icon(painterResource(R.drawable.ic_edit), contentDescription = stringResource(R.string.accion_modificar))
            }
            IconButton(onClick = onEliminar) {
                Icon(
                    painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(R.string.accion_eliminar),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/** Campo de búsqueda con botón para limpiarlo ("Mostrar todos"). */
@Composable
fun BarraBusqueda(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    soloDigitos: Boolean = false,
    maxCaracteres: Int = 20,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = { nuevo ->
            val filtrado = if (soloDigitos) nuevo.filter(Char::isDigit) else nuevo
            onCambio(filtrado.take(maxCaracteres))
        },
        label = { Text(etiqueta) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        trailingIcon = {
            if (valor.isNotEmpty()) {
                IconButton(onClick = { onCambio("") }) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.accion_mostrar_todos))
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (soloDigitos) KeyboardType.Number else KeyboardType.Text,
            imeAction = ImeAction.Search,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * Plantilla de los formularios Agregar/Modificar: campos desplazables y, al final,
 * Guardar + "Vaciar todo" (al crear) o "Restaurar todo" (al editar).
 */
@Composable
fun FormularioGestion(
    titulo: String,
    esEdicion: Boolean,
    cargando: Boolean,
    guardando: Boolean,
    error: UiText?,
    onAtras: () -> Unit,
    onGuardar: () -> Unit,
    onReiniciar: () -> Unit,
    modifier: Modifier = Modifier,
    // Se desactiva mientras se arrastra un mapa dentro del formulario, para que el gesto mueva el mapa.
    desplazable: Boolean = true,
    textoGuardar: String = stringResource(R.string.accion_guardar),
    // Nulo oculta el botón (por ejemplo, Agregar comentario no tiene "Vaciar todo").
    textoReiniciar: String? = stringResource(if (esEdicion) R.string.accion_restaurar_todo else R.string.accion_vaciar_todo),
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = { RutasTopBar(titulo = titulo, onAtras = onAtras) },
        snackbarHost = { SnackbarHost(LocalAvisos.current.host) },
    ) { padding ->
        if (cargando) {
            PantallaCargando(Modifier.padding(padding))
        } else Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState(), enabled = desplazable)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                contenido()
                error?.let { Mensaje(it) }
                Spacer(Modifier.height(4.dp))
                BotonPrimario(texto = textoGuardar, onClick = onGuardar, cargando = guardando)
                textoReiniciar?.let { BotonSecundario(texto = it, onClick = onReiniciar, habilitado = !guardando) }
            }
        }
    }
}
