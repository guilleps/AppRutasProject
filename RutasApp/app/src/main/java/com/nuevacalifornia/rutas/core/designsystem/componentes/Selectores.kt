package com.nuevacalifornia.rutas.core.designsystem.componentes

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.ui.UiText
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Lista desplegable de solo lectura. [opciones] vacía muestra [textoSinOpciones] y queda deshabilitada
 * (por ejemplo, "No existen rutas" en el CU Agregar horario).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SelectorDesplegable(
    etiqueta: String,
    opciones: List<T>,
    seleccion: T?,
    textoDe: (T) -> String,
    onSeleccion: (T) -> Unit,
    modifier: Modifier = Modifier,
    error: UiText? = null,
    habilitado: Boolean = true,
    textoSinOpciones: String? = null,
) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    val sinOpciones = opciones.isEmpty()
    ExposedDropdownMenuBox(
        expanded = abierto && !sinOpciones,
        onExpandedChange = { if (habilitado && !sinOpciones) abierto = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = seleccion?.let(textoDe) ?: if (sinOpciones) textoSinOpciones.orEmpty() else "",
            onValueChange = {},
            readOnly = true,
            enabled = habilitado && !sinOpciones,
            label = { Text(etiqueta) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = abierto) },
            isError = error != null,
            supportingText = error?.let { { Text(it.asString()) } },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = habilitado && !sinOpciones),
        )
        ExposedDropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(textoDe(opcion)) },
                    onClick = {
                        onSeleccion(opcion)
                        abierto = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

private val FORMATO_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

fun LocalTime.aTextoHora(): String = format(FORMATO_HORA)

/** Campo de hora: al tocarlo abre un selector de hora de 24 h. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoHora(
    etiqueta: String,
    hora: LocalTime?,
    onHora: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
    error: UiText? = null,
    habilitado: Boolean = true,
) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = hora?.aTextoHora().orEmpty(),
        onValueChange = {},
        readOnly = true,
        enabled = habilitado,
        label = { Text(etiqueta) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_schedule), contentDescription = null) },
        trailingIcon = {
            TextButton(onClick = { abierto = true }, enabled = habilitado) {
                Text(stringResource(R.string.accion_elegir))
            }
        },
        isError = error != null,
        supportingText = error?.let { { Text(it.asString()) } },
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
    )
    if (abierto) {
        val inicial = hora ?: LocalTime.of(6, 0)
        val estado = rememberTimePickerState(initialHour = inicial.hour, initialMinute = inicial.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { abierto = false },
            title = { Text(etiqueta) },
            text = { TimePicker(state = estado) },
            confirmButton = {
                TextButton(onClick = {
                    onHora(LocalTime.of(estado.hour, estado.minute))
                    abierto = false
                }) { Text(stringResource(R.string.accion_aceptar)) }
            },
            dismissButton = {
                TextButton(onClick = { abierto = false }) { Text(stringResource(R.string.accion_cancelar)) }
            },
        )
    }
}
