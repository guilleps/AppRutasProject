package com.nuevacalifornia.rutas.feature.pasajero

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.designsystem.componentes.EnConstruccion
import com.nuevacalifornia.rutas.core.designsystem.componentes.RutasTopBar
import com.nuevacalifornia.rutas.core.designsystem.theme.RutasTheme
import com.nuevacalifornia.rutas.feature.pasajero.ajustes.AjustesRoute

/** Pestañas del pasajero, en el orden de la pantalla i_Principal del documento. */
enum class TabPasajero(@param:StringRes val titulo: Int, @param:DrawableRes val icono: Int) {
    AJUSTES(R.string.tab_ajustes, R.drawable.ic_settings),
    INFO(R.string.tab_info, R.drawable.ic_info),
    MAPA(R.string.tab_mapa, R.drawable.ic_map),
    COMENTARIOS(R.string.tab_comentarios, R.drawable.ic_forum),
    PERFIL(R.string.tab_perfil, R.drawable.ic_person),
}

/**
 * Contenedor del pasajero con barra inferior de 5 pestañas (F3.1). El mapa es la pestaña
 * inicial. Cada pestaña conserva su estado al cambiar de una a otra.
 */
@Composable
fun PasajeroShell() {
    var actual by rememberSaveable { mutableStateOf(TabPasajero.MAPA) }
    val estados = rememberSaveableStateHolder()

    Scaffold(
        topBar = { RutasTopBar(titulo = stringResource(actual.titulo)) },
        bottomBar = {
            NavigationBar(containerColor = RutasTheme.marca.barraNavegacion) {
                TabPasajero.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == actual,
                        onClick = { actual = tab },
                        icon = { Icon(painterResource(tab.icono), contentDescription = null) },
                        label = { Text(stringResource(tab.titulo)) },
                    )
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        estados.SaveableStateProvider(actual.name) {
            when (actual) {
                TabPasajero.AJUSTES -> AjustesRoute(modifier)
                TabPasajero.INFO -> EnConstruccion(fase = "F3", modifier = modifier)
                TabPasajero.MAPA -> EnConstruccion(fase = "F4", modifier = modifier)
                TabPasajero.COMENTARIOS -> EnConstruccion(fase = "F3", modifier = modifier)
                TabPasajero.PERFIL -> EnConstruccion(fase = "F3", modifier = modifier)
            }
        }
    }
}
