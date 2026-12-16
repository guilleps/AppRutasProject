package com.nuevacalifornia.rutas.feature.pasajero

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.designsystem.componentes.EnConstruccion
import com.nuevacalifornia.rutas.core.designsystem.componentes.Pantalla
import com.nuevacalifornia.rutas.core.designsystem.theme.RutasTheme
import com.nuevacalifornia.rutas.core.ui.LocalAvisos
import com.nuevacalifornia.rutas.core.ui.rememberAvisos
import com.nuevacalifornia.rutas.feature.comentarios.AgregarComentarioKey
import com.nuevacalifornia.rutas.feature.comentarios.AgregarComentarioRoute
import com.nuevacalifornia.rutas.feature.comentarios.ComentariosKey
import com.nuevacalifornia.rutas.feature.comentarios.ComentariosRoute
import com.nuevacalifornia.rutas.feature.pasajero.ajustes.AjustesRoute
import com.nuevacalifornia.rutas.feature.pasajero.informacion.InfoHorariosRoute
import com.nuevacalifornia.rutas.feature.pasajero.informacion.InfoRutasRoute
import com.nuevacalifornia.rutas.feature.pasajero.informacion.InfoTarifasRoute
import com.nuevacalifornia.rutas.feature.pasajero.informacion.InformacionScreen
import com.nuevacalifornia.rutas.feature.pasajero.informacion.SeccionInfo
import com.nuevacalifornia.rutas.feature.pasajero.perfil.EditarPerfilRoute
import com.nuevacalifornia.rutas.feature.pasajero.perfil.PerfilRoute
import kotlinx.serialization.Serializable

/** Pestañas del pasajero, en el orden de la pantalla i_Principal del documento. */
enum class TabPasajero(@param:StringRes val titulo: Int, @param:DrawableRes val icono: Int) {
    AJUSTES(R.string.tab_ajustes, R.drawable.ic_settings),
    INFO(R.string.tab_info, R.drawable.ic_info),
    MAPA(R.string.tab_mapa, R.drawable.ic_map),
    COMENTARIOS(R.string.tab_comentarios, R.drawable.ic_forum),
    PERFIL(R.string.tab_perfil, R.drawable.ic_person),
}

/* Claves del grafo del pasajero. Comentarios usa las claves compartidas con el administrador. */
@Serializable data object AjustesKey : NavKey
@Serializable data object MapaKey : NavKey
@Serializable data object InfoKey : NavKey
@Serializable data object InfoRutasKey : NavKey
@Serializable data object InfoTarifasKey : NavKey
@Serializable data object InfoHorariosKey : NavKey
@Serializable data object PerfilKey : NavKey
@Serializable data object EditarPerfilKey : NavKey

/**
 * Contenedor del pasajero con barra inferior de 5 pestañas (F3.1). El mapa es la pestaña inicial.
 * Cada pestaña tiene su propia pila de navegación y la conserva al cambiar de una a otra;
 * tocar la pestaña activa vuelve a su pantalla principal.
 */
@Composable
fun PasajeroShell() {
    var actual by rememberSaveable { mutableStateOf(TabPasajero.MAPA) }
    val estados = rememberSaveableStateHolder()
    val pilas = mapOf(
        TabPasajero.AJUSTES to rememberNavBackStack(AjustesKey),
        TabPasajero.INFO to rememberNavBackStack(InfoKey),
        TabPasajero.MAPA to rememberNavBackStack(MapaKey),
        TabPasajero.COMENTARIOS to rememberNavBackStack(ComentariosKey),
        TabPasajero.PERFIL to rememberNavBackStack(PerfilKey),
    )
    val pila = pilas.getValue(actual)

    // Atrás en la raíz de otra pestaña vuelve al mapa; en el mapa, sale de la app (comportamiento del sistema).
    BackHandler(enabled = pila.size == 1 && actual != TabPasajero.MAPA) { actual = TabPasajero.MAPA }

    // Un único host de mensajes: el aviso de un formulario se ve en la pantalla a la que se vuelve.
    CompositionLocalProvider(LocalAvisos provides rememberAvisos()) {
        Scaffold(
            bottomBar = {
                NavigationBar(containerColor = RutasTheme.marca.barraNavegacion) {
                    TabPasajero.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == actual,
                            onClick = {
                                if (tab == actual) pilas.getValue(tab).volverARaiz() else actual = tab
                            },
                            icon = { Icon(painterResource(tab.icono), contentDescription = null) },
                            label = { Text(stringResource(tab.titulo)) },
                        )
                    }
                }
            },
        ) { padding ->
            val modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
            estados.SaveableStateProvider(actual.name) {
                GrafoPestana(pila = pila, modifier = modifier)
            }
        }
    }
}

@Composable
private fun GrafoPestana(pila: NavBackStack<NavKey>, modifier: Modifier) {
    val atras: () -> Unit = { if (pila.size > 1) pila.removeLastOrNull() }
    val ir: (NavKey) -> Unit = { pila.add(it) }
    NavDisplay(
        backStack = pila,
        onBack = atras,
        modifier = modifier,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<MapaKey> {
                Pantalla(titulo = stringResource(R.string.tab_mapa)) { padding ->
                    EnConstruccion(fase = "F4", modifier = Modifier.padding(padding))
                }
            }

            entry<InfoKey> {
                InformacionScreen(
                    onAbrir = { seccion ->
                        ir(
                            when (seccion) {
                                SeccionInfo.RUTAS -> InfoRutasKey
                                SeccionInfo.TARIFAS -> InfoTarifasKey
                                SeccionInfo.HORARIOS -> InfoHorariosKey
                            },
                        )
                    },
                )
            }
            entry<InfoRutasKey> { InfoRutasRoute(onAtras = atras) }
            entry<InfoTarifasKey> { InfoTarifasRoute(onAtras = atras) }
            entry<InfoHorariosKey> { InfoHorariosRoute(onAtras = atras) }

            entry<ComentariosKey> {
                ComentariosRoute(onAtras = null, onComentar = { rutaId -> ir(AgregarComentarioKey(rutaId)) })
            }
            entry<AgregarComentarioKey> { clave -> AgregarComentarioRoute(rutaInicial = clave.rutaId, onCerrar = atras) }

            entry<PerfilKey> { PerfilRoute(onEditar = { ir(EditarPerfilKey) }) }
            entry<EditarPerfilKey> { EditarPerfilRoute(onCerrar = atras) }

            entry<AjustesKey> {
                Pantalla(titulo = stringResource(R.string.tab_ajustes)) { padding ->
                    AjustesRoute(Modifier.padding(padding))
                }
            }
        },
    )
}

private fun NavBackStack<NavKey>.volverARaiz() {
    while (size > 1) removeLastOrNull()
}
