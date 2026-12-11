package com.nuevacalifornia.rutas.feature.admin

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.designsystem.componentes.EnConstruccion
import com.nuevacalifornia.rutas.core.designsystem.componentes.RutasTopBar
import com.nuevacalifornia.rutas.core.ui.LocalAvisos
import com.nuevacalifornia.rutas.core.ui.rememberAvisos
import com.nuevacalifornia.rutas.feature.admin.choferes.ChoferFormRoute
import com.nuevacalifornia.rutas.feature.admin.choferes.ChoferesRoute
import com.nuevacalifornia.rutas.feature.admin.gestionar.GestionarRoute
import com.nuevacalifornia.rutas.feature.admin.horarios.HorarioFormRoute
import com.nuevacalifornia.rutas.feature.admin.horarios.HorariosRoute
import com.nuevacalifornia.rutas.feature.admin.rutas.RutaFormRoute
import com.nuevacalifornia.rutas.feature.admin.rutas.RutasRoute
import com.nuevacalifornia.rutas.feature.admin.tarifas.TarifaFormRoute
import com.nuevacalifornia.rutas.feature.admin.tarifas.TarifasRoute
import com.nuevacalifornia.rutas.feature.admin.unidades.UnidadFormRoute
import com.nuevacalifornia.rutas.feature.admin.unidades.UnidadesRoute
import kotlinx.serialization.Serializable

/** Secciones del menú Gestionar (CU 14–35). */
enum class SeccionAdmin(@param:StringRes val titulo: Int, @param:DrawableRes val icono: Int) {
    HORARIOS(R.string.admin_horarios, R.drawable.ic_schedule),
    TARIFAS(R.string.admin_tarifas, R.drawable.ic_receipt_long),
    RUTAS(R.string.admin_rutas, R.drawable.ic_alt_route),
    CONDUCTORES(R.string.admin_conductores, R.drawable.ic_badge),
    VEHICULOS(R.string.admin_vehiculos, R.drawable.ic_directions_bus),
    COMENTARIOS(R.string.admin_comentarios, R.drawable.ic_chat),
}

/*
 * Claves del grafo del administrador. Agregar y Modificar comparten formulario (plan §2.4):
 * `id = null` crea un registro y `id = 5` edita el 5.
 */
@Serializable data object GestionarKey : NavKey
@Serializable data object HorariosKey : NavKey
@Serializable data class HorarioFormKey(val id: Long? = null) : NavKey
@Serializable data object TarifasKey : NavKey
@Serializable data class TarifaFormKey(val id: Long? = null, val rutaId: Long? = null) : NavKey
@Serializable data object RutasKey : NavKey
@Serializable data class RutaFormKey(val id: Long? = null) : NavKey
@Serializable data object ChoferesKey : NavKey
@Serializable data class ChoferFormKey(val id: Long? = null) : NavKey
@Serializable data object UnidadesKey : NavKey
@Serializable data class UnidadFormKey(val id: Long? = null) : NavKey
@Serializable data object ComentariosAdminKey : NavKey

private fun SeccionAdmin.clave(): NavKey = when (this) {
    SeccionAdmin.HORARIOS -> HorariosKey
    SeccionAdmin.TARIFAS -> TarifasKey
    SeccionAdmin.RUTAS -> RutasKey
    SeccionAdmin.CONDUCTORES -> ChoferesKey
    SeccionAdmin.VEHICULOS -> UnidadesKey
    SeccionAdmin.COMENTARIOS -> ComentariosAdminKey
}

/** Grafo del administrador: menú "Gestionar", listas y formularios. */
@Composable
fun AdminShell() {
    val backStack = rememberNavBackStack(GestionarKey)
    val atras: () -> Unit = { if (backStack.size > 1) backStack.removeLastOrNull() }
    val ir: (NavKey) -> Unit = { backStack.add(it) }

    // Un único host de mensajes para todo el grafo: "Guardado exitoso" se ve aunque el formulario ya se cerró.
    CompositionLocalProvider(LocalAvisos provides rememberAvisos()) {
        NavDisplay(
            backStack = backStack,
            onBack = atras,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<GestionarKey> { GestionarRoute(onAbrirSeccion = { ir(it.clave()) }) }

                entry<TarifasKey> {
                    TarifasRoute(
                        onAtras = atras,
                        onAgregar = { rutaId -> ir(TarifaFormKey(rutaId = rutaId)) },
                        onEditar = { ir(TarifaFormKey(id = it)) },
                    )
                }
                entry<TarifaFormKey> { clave -> TarifaFormRoute(clave = clave, onCerrar = atras) }

                entry<ChoferesKey> {
                    ChoferesRoute(onAtras = atras, onAgregar = { ir(ChoferFormKey()) }, onEditar = { ir(ChoferFormKey(it)) })
                }
                entry<ChoferFormKey> { clave -> ChoferFormRoute(id = clave.id, onCerrar = atras) }

                entry<HorariosKey> {
                    HorariosRoute(onAtras = atras, onAgregar = { ir(HorarioFormKey()) }, onEditar = { ir(HorarioFormKey(it)) })
                }
                entry<HorarioFormKey> { clave -> HorarioFormRoute(id = clave.id, onCerrar = atras) }

                entry<UnidadesKey> {
                    UnidadesRoute(onAtras = atras, onAgregar = { ir(UnidadFormKey()) }, onEditar = { ir(UnidadFormKey(it)) })
                }
                entry<UnidadFormKey> { clave -> UnidadFormRoute(id = clave.id, onCerrar = atras) }

                entry<RutasKey> {
                    RutasRoute(onAtras = atras, onAgregar = { ir(RutaFormKey()) }, onEditar = { ir(RutaFormKey(it)) })
                }
                entry<RutaFormKey> { clave -> RutaFormRoute(id = clave.id, onCerrar = atras) }

                entry<ComentariosAdminKey> { SeccionPendiente(SeccionAdmin.COMENTARIOS, fase = "F3", onAtras = atras) }
            },
        )
    }
}

@Composable
private fun SeccionPendiente(seccion: SeccionAdmin, fase: String, onAtras: () -> Unit) {
    Scaffold(
        topBar = { RutasTopBar(titulo = stringResource(seccion.titulo), onAtras = onAtras) },
    ) { padding ->
        EnConstruccion(fase = fase, modifier = Modifier.padding(padding))
    }
}
