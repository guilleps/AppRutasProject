package com.nuevacalifornia.rutas.feature.auth

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.nuevacalifornia.rutas.feature.auth.inicio.InicioScreen
import com.nuevacalifornia.rutas.feature.auth.login.LoginRoute
import com.nuevacalifornia.rutas.feature.auth.recuperar.RecuperarRoute
import com.nuevacalifornia.rutas.feature.auth.registro.RegistroRoute
import kotlinx.serialization.Serializable

/* Claves del grafo de autenticación. Los argumentos viajan tipados en la clave. */

@Serializable
data object InicioKey : NavKey

@Serializable
data class LoginKey(val aviso: AvisoLogin? = null, val correo: String? = null) : NavKey

@Serializable
data object RegistroKey : NavKey

@Serializable
data object RecuperarKey : NavKey

/** Aviso que muestra el login al volver de otro flujo. */
@Serializable
enum class AvisoLogin { CUENTA_CREADA, CONTRASENA_RESTABLECIDA }

/** Grafo de autenticación: Inicio → Login → (Registro | Recuperar contraseña). */
@Composable
fun AuthFlow() {
    val backStack = rememberNavBackStack(InicioKey)
    NavDisplay(
        backStack = backStack,
        onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<InicioKey> {
                InicioScreen(onEmpezar = { backStack.add(LoginKey()) })
            }
            entry<LoginKey> { clave ->
                LoginRoute(
                    clave = clave,
                    onCrearCuenta = { backStack.add(RegistroKey) },
                    onRecuperar = { backStack.add(RecuperarKey) },
                )
            }
            entry<RegistroKey> {
                RegistroRoute(
                    onAtras = { backStack.removeLastOrNull() },
                    onRegistrado = { correo -> backStack.volverALogin(AvisoLogin.CUENTA_CREADA, correo) },
                )
            }
            entry<RecuperarKey> {
                RecuperarRoute(
                    onAtras = { backStack.removeLastOrNull() },
                    onRestablecida = { correo -> backStack.volverALogin(AvisoLogin.CONTRASENA_RESTABLECIDA, correo) },
                )
            }
        },
    )
}

/**
 * Deja la pila como [Inicio, Login(aviso, correo)]: el formulario terminado no queda en el
 * historial (volver atrás no debe reabrir un registro ya enviado).
 */
private fun NavBackStack<NavKey>.volverALogin(aviso: AvisoLogin, correo: String) {
    removeAll { it !is InicioKey }
    add(LoginKey(aviso = aviso, correo = correo))
}
