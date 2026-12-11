package com.nuevacalifornia.rutas.core.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel

/** Guarda un `ViewModelStore` por alcance; sobrevive a rotaciones porque vive en un ViewModel. */
internal class AlcancesViewModel : ViewModel() {
    private val stores = mutableMapOf<String, ViewModelStore>()

    fun store(clave: String): ViewModelStore = stores.getOrPut(clave) { ViewModelStore() }

    fun liberar(clave: String) {
        stores.remove(clave)?.clear()
    }

    override fun onCleared() {
        stores.values.forEach(ViewModelStore::clear)
        stores.clear()
    }
}

/**
 * Da a [contenido] su propio `ViewModelStore`, que se limpia cuando el contenido sale de la
 * composición (salvo por un cambio de configuración). Así, al cerrar sesión se destruyen todos
 * los ViewModels del grafo anterior y ningún dato de un usuario queda en memoria para el siguiente.
 */
@Composable
fun AlcanceViewModels(clave: String, contenido: @Composable () -> Unit) {
    val padre = checkNotNull(LocalViewModelStoreOwner.current) { "Se necesita un ViewModelStoreOwner" }
    val alcances: AlcancesViewModel = viewModel(viewModelStoreOwner = padre)
    val activity = LocalActivity.current

    val owner = remember(clave, padre) {
        object : ViewModelStoreOwner, HasDefaultViewModelProviderFactory {
            override val viewModelStore: ViewModelStore = alcances.store(clave)

            // Se delega en la fábrica de la Activity (la de Hilt) para poder crear @HiltViewModel.
            override val defaultViewModelProviderFactory: ViewModelProvider.Factory
                get() = (padre as HasDefaultViewModelProviderFactory).defaultViewModelProviderFactory

            override val defaultViewModelCreationExtras: CreationExtras
                get() = (padre as HasDefaultViewModelProviderFactory).defaultViewModelCreationExtras
        }
    }

    DisposableEffect(clave) {
        onDispose {
            if (activity?.isChangingConfigurations != true) alcances.liberar(clave)
        }
    }

    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
        contenido()
    }
}
