package com.nuevacalifornia.rutas.data.sesion

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.nuevacalifornia.rutas.domain.model.EstadoSesion
import com.nuevacalifornia.rutas.domain.model.Rol
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Persistencia de la sesión. Es un detalle de la capa de datos (el dominio solo ve el estado). */
interface AlmacenSesion {
    val estado: Flow<EstadoSesion>
    suspend fun guardar(usuarioId: Long, rol: Rol, token: String)
    suspend fun limpiar()
}

/**
 * Sesión en DataStore. El archivo queda en el almacenamiento privado de la app y está excluido
 * de los respaldos (ver `data_extraction_rules.xml`). En la Fase 6, con un JWT real, conviene
 * cifrar el token (por ejemplo con Tink + Android Keystore).
 */
@Singleton
class DataStoreAlmacenSesion @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : AlmacenSesion {

    override val estado: Flow<EstadoSesion> = dataStore.data
        .catch { error -> if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw error }
        .map { prefs ->
            val id = prefs[USUARIO_ID]
            val rol = prefs[ROL]?.let { valor -> Rol.entries.firstOrNull { it.name == valor } }
            if (id != null && rol != null && prefs[TOKEN] != null) {
                EstadoSesion.Autenticado(id, rol)
            } else {
                EstadoSesion.NoAutenticado
            }
        }

    override suspend fun guardar(usuarioId: Long, rol: Rol, token: String) {
        dataStore.edit { prefs ->
            prefs[USUARIO_ID] = usuarioId
            prefs[ROL] = rol.name
            prefs[TOKEN] = token
        }
    }

    override suspend fun limpiar() {
        dataStore.edit { prefs ->
            prefs.remove(USUARIO_ID)
            prefs.remove(ROL)
            prefs.remove(TOKEN)
        }
    }

    private companion object {
        val USUARIO_ID = longPreferencesKey("usuario_id")
        val ROL = stringPreferencesKey("rol")
        val TOKEN = stringPreferencesKey("token")
    }
}
