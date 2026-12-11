package com.nuevacalifornia.rutas

import android.app.Application
import android.util.Log
import com.nuevacalifornia.rutas.core.di.ApplicationScope
import com.nuevacalifornia.rutas.data.seed.CargaInicial
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@HiltAndroidApp
class RutasApplication : Application() {

    @Inject lateinit var cargaInicial: CargaInicial

    @Inject @ApplicationScope
    lateinit var scopeAplicacion: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.USAR_DATOS_SIMULADOS) {
            // Se adelanta la carga del seed para que la primera pantalla ya tenga datos.
            // Los repositorios que lo necesitan vuelven a llamar a asegurarCargado() (idempotente).
            scopeAplicacion.launch {
                runCatching { cargaInicial.asegurarCargado() }
                    .onFailure { Log.e(TAG, "No se pudo cargar el seed", it) }
            }
        }
    }

    private companion object {
        const val TAG = "RutasApplication"
    }
}
