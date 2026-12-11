package com.nuevacalifornia.rutas.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.nuevacalifornia.rutas.data.local.RutasDatabase
import com.nuevacalifornia.rutas.data.local.dao.CensuraDao
import com.nuevacalifornia.rutas.data.local.dao.ChoferDao
import com.nuevacalifornia.rutas.data.local.dao.ComentarioDao
import com.nuevacalifornia.rutas.data.local.dao.HorarioDao
import com.nuevacalifornia.rutas.data.local.dao.TarifaDao
import com.nuevacalifornia.rutas.data.local.dao.UnidadDao
import com.nuevacalifornia.rutas.data.local.dao.UsuarioDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json

@Module
@InstallIn(SingletonComponent::class)
object CoroutinesModule {
    @Provides
    @IoDispatcher
    fun dispatcherIo(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @DefaultDispatcher
    fun dispatcherDefault(): CoroutineDispatcher = Dispatchers.Default

    /** SupervisorJob: el fallo de una tarea de fondo no cancela a las demás. */
    @Provides
    @Singleton
    @ApplicationScope
    fun applicationScope(@DefaultDispatcher dispatcher: CoroutineDispatcher): CoroutineScope =
        CoroutineScope(SupervisorJob() + dispatcher)

    /** Reloj inyectable: permite controlar el tiempo en los tests. */
    @Provides
    fun reloj(): Clock = Clock.systemDefaultZone()
}

@Module
@InstallIn(SingletonComponent::class)
object DatosModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): RutasDatabase =
        Room.databaseBuilder(context, RutasDatabase::class.java, RutasDatabase.NOMBRE)
            .setDriver(BundledSQLiteDriver())
            .build()

    @Provides fun usuarioDao(db: RutasDatabase): UsuarioDao = db.usuarioDao()
    @Provides fun horarioDao(db: RutasDatabase): HorarioDao = db.horarioDao()
    @Provides fun tarifaDao(db: RutasDatabase): TarifaDao = db.tarifaDao()
    @Provides fun choferDao(db: RutasDatabase): ChoferDao = db.choferDao()
    @Provides fun unidadDao(db: RutasDatabase): UnidadDao = db.unidadDao()
    @Provides fun comentarioDao(db: RutasDatabase): ComentarioDao = db.comentarioDao()
    @Provides fun censuraDao(db: RutasDatabase): CensuraDao = db.censuraDao()

    @Provides
    @Singleton
    fun dataStoreSesion(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("sesion") }

    @Provides
    @Singleton
    fun json(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }
}
