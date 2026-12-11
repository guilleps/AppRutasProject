package com.nuevacalifornia.rutas.feature.admin.rutas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.nuevacalifornia.rutas.domain.model.Coordenada
import com.nuevacalifornia.rutas.domain.model.Sentido

/** Plaza de Armas de Trujillo: centro por defecto del mapa. */
private val TRUJILLO = LatLng(-8.1116, -79.0287)

private fun Coordenada.aLatLng() = LatLng(latitud, longitud)

/**
 * Mapa para marcar el recorrido (CU Agregar/Modificar ruta, D13): cada toque agrega un punto al
 * sentido activo. El otro sentido se ve atenuado como referencia.
 *
 * [onArrastrando] avisa cuando un dedo está sobre el mapa para que el formulario no se desplace.
 */
@Composable
fun MapaRecorrido(
    datos: RutaDatos,
    sentido: Sentido,
    habilitado: Boolean,
    onTocarMapa: (Coordenada) -> Unit,
    onArrastrando: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val camara = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(TRUJILLO, 13f)
    }
    val arrastrando by rememberUpdatedState(onArrastrando)

    // Al abrir una ruta existente, encuadra su recorrido una sola vez.
    LaunchedEffect(Unit) {
        val todos = (datos.ida + datos.vuelta).map { it.aLatLng() }
        if (todos.size >= 2) {
            val limites = LatLngBounds.builder().apply { todos.forEach(::include) }.build()
            runCatching { camara.move(CameraUpdateFactory.newLatLngBounds(limites, 80)) }
        }
    }

    val color = colorDeHex(datos.color)
    val otro = if (sentido == Sentido.IDA) Sentido.VUELTA else Sentido.IDA
    val activos = datos.puntos(sentido).map { it.aLatLng() }
    val referencia = datos.puntos(otro).map { it.aLatLng() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(360.dp)
            .clip(MaterialTheme.shapes.medium)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    arrastrando(true)
                    waitForUpOrCancellation(pass = PointerEventPass.Initial)
                    arrastrando(false)
                }
            },
    ) {
        GoogleMap(
            cameraPositionState = camara,
            uiSettings = MapUiSettings(zoomControlsEnabled = true, mapToolbarEnabled = false),
            onMapClick = { if (habilitado) onTocarMapa(Coordenada(it.latitude, it.longitude)) },
        ) {
            if (referencia.size >= 2) {
                Polyline(points = referencia, color = color.copy(alpha = 0.35f), width = 8f)
            }
            if (activos.size >= 2) {
                Polyline(points = activos, color = color, width = 12f)
            }
            activos.forEachIndexed { indice, punto ->
                Circle(
                    center = punto,
                    radius = if (indice == 0) 45.0 else 25.0,
                    fillColor = color,
                    strokeColor = MaterialTheme.colorScheme.surface,
                    strokeWidth = 4f,
                )
            }
        }
    }
}
