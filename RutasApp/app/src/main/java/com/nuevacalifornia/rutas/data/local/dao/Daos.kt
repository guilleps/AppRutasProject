package com.nuevacalifornia.rutas.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import com.nuevacalifornia.rutas.data.local.entity.ChoferEntity
import com.nuevacalifornia.rutas.data.local.entity.ComentarioEntity
import com.nuevacalifornia.rutas.data.local.entity.HorarioEntity
import com.nuevacalifornia.rutas.data.local.entity.PalabraCensuradaEntity
import com.nuevacalifornia.rutas.data.local.entity.PuntoRutaEntity
import com.nuevacalifornia.rutas.data.local.entity.RutaConPuntos
import com.nuevacalifornia.rutas.data.local.entity.RutaEntity
import com.nuevacalifornia.rutas.data.local.entity.TarifaEntity
import com.nuevacalifornia.rutas.data.local.entity.UnidadEntity
import com.nuevacalifornia.rutas.data.local.entity.UsuarioEntity
import kotlinx.coroutines.flow.Flow

/*
 * DAOs: todas las consultas usan parámetros enlazados (nunca SQL armado con texto),
 * lo que evita inyección SQL. Las lecturas que alimentan la UI devuelven Flow.
 */

@Dao
interface UsuarioDao {
    @Insert
    suspend fun insertar(usuario: UsuarioEntity): Long

    @Query("SELECT * FROM usuarios WHERE correo = :correo LIMIT 1")
    suspend fun buscarPorCorreo(correo: String): UsuarioEntity?

    @Query("SELECT COUNT(*) FROM usuarios WHERE celular = :celular")
    suspend fun contarPorCelular(celular: String): Int

    @Query("SELECT * FROM usuarios WHERE id = :id")
    fun observar(id: Long): Flow<UsuarioEntity?>

    @Query("UPDATE usuarios SET hash_contrasena = :hash WHERE id = :id")
    suspend fun actualizarHash(id: Long, hash: String)

    @Query("SELECT COUNT(*) FROM usuarios WHERE celular = :celular AND id != :excluirId")
    suspend fun contarPorCelularExcepto(celular: String, excluirId: Long): Int

    @Query("UPDATE usuarios SET nombre = :nombre, apellido = :apellido, celular = :celular WHERE id = :id")
    suspend fun actualizarDatos(id: Long, nombre: String, apellido: String, celular: String): Int

    @Query("SELECT foto_uri FROM usuarios WHERE id = :id")
    suspend fun fotoDe(id: Long): String?

    @Query("UPDATE usuarios SET foto_uri = :fotoUri WHERE id = :id")
    suspend fun actualizarFoto(id: Long, fotoUri: String?): Int

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun contar(): Int
}

@Dao
interface RutaDao {
    @Transaction
    @Query("SELECT * FROM rutas ORDER BY letra")
    fun observarTodas(): Flow<List<RutaConPuntos>>

    @Transaction
    @Query("SELECT * FROM rutas WHERE id = :id")
    fun observar(id: Long): Flow<RutaConPuntos?>

    @Insert
    suspend fun insertar(ruta: RutaEntity): Long

    @Update
    suspend fun actualizar(ruta: RutaEntity): Int

    @Query("DELETE FROM rutas WHERE id = :id")
    suspend fun eliminar(id: Long): Int

    @Query("SELECT COUNT(*) FROM rutas WHERE letra = :letra AND id != :excluirId")
    suspend fun contarPorLetra(letra: String, excluirId: Long): Int

    @Insert
    suspend fun insertarPuntos(puntos: List<PuntoRutaEntity>)

    @Query("DELETE FROM puntos_ruta WHERE ruta_id = :rutaId")
    suspend fun eliminarPuntos(rutaId: Long)

    @Query("SELECT COUNT(*) FROM rutas")
    suspend fun contar(): Int
}

@Dao
interface HorarioDao {
    @Query("SELECT * FROM horarios")
    fun observarTodos(): Flow<List<HorarioEntity>>

    @Query("SELECT * FROM horarios WHERE ruta_id = :rutaId")
    fun observarDeRuta(rutaId: Long): Flow<HorarioEntity?>

    @Query("SELECT COUNT(*) FROM horarios WHERE ruta_id = :rutaId AND id != :excluirId")
    suspend fun contarDeRuta(rutaId: Long, excluirId: Long): Int

    @Insert
    suspend fun insertar(horario: HorarioEntity): Long

    @Insert
    suspend fun insertarTodos(horarios: List<HorarioEntity>)

    @Update
    suspend fun actualizar(horario: HorarioEntity): Int

    @Query("DELETE FROM horarios WHERE id = :id")
    suspend fun eliminar(id: Long): Int
}

@Dao
interface TarifaDao {
    @Query("SELECT * FROM tarifas ORDER BY ruta_id, precio_centimos DESC")
    fun observarTodas(): Flow<List<TarifaEntity>>

    @Query("SELECT * FROM tarifas WHERE ruta_id = :rutaId ORDER BY precio_centimos DESC")
    fun observarDeRuta(rutaId: Long): Flow<List<TarifaEntity>>

    @Query("SELECT * FROM tarifas WHERE id = :id")
    fun observar(id: Long): Flow<TarifaEntity?>

    @Query("SELECT COUNT(*) FROM tarifas WHERE ruta_id = :rutaId AND tipo = :tipo AND id != :excluirId")
    suspend fun contarTipoEnRuta(rutaId: Long, tipo: String, excluirId: Long): Int

    @Insert
    suspend fun insertar(tarifa: TarifaEntity): Long

    @Insert
    suspend fun insertarTodas(tarifas: List<TarifaEntity>)

    @Update
    suspend fun actualizar(tarifa: TarifaEntity): Int

    @Query("DELETE FROM tarifas WHERE id = :id")
    suspend fun eliminar(id: Long): Int
}

@Dao
interface ChoferDao {
    @Query("SELECT * FROM choferes WHERE (:prefijoDni IS NULL OR dni LIKE :prefijoDni || '%') ORDER BY apellido, nombre")
    fun observar(prefijoDni: String?): Flow<List<ChoferEntity>>

    @Query("SELECT * FROM choferes WHERE id = :id")
    fun observarPorId(id: Long): Flow<ChoferEntity?>

    @Query(
        "SELECT * FROM choferes WHERE id NOT IN " +
            "(SELECT chofer_id FROM unidades WHERE chofer_id IS NOT NULL) ORDER BY apellido, nombre",
    )
    fun observarDisponibles(): Flow<List<ChoferEntity>>

    @Query("SELECT COUNT(*) FROM choferes WHERE dni = :dni AND id != :excluirId")
    suspend fun contarPorDni(dni: String, excluirId: Long): Int

    @Query("SELECT COUNT(*) FROM choferes WHERE numero_licencia = :licencia AND id != :excluirId")
    suspend fun contarPorLicencia(licencia: String, excluirId: Long): Int

    @Insert
    suspend fun insertar(chofer: ChoferEntity): Long

    @Insert
    suspend fun insertarTodos(choferes: List<ChoferEntity>)

    @Update
    suspend fun actualizar(chofer: ChoferEntity): Int

    @Query("DELETE FROM choferes WHERE id = :id")
    suspend fun eliminar(id: Long): Int
}

@Dao
interface UnidadDao {
    @Query("SELECT * FROM unidades WHERE (:prefijoNumero IS NULL OR numero LIKE :prefijoNumero || '%') ORDER BY numero")
    fun observar(prefijoNumero: String?): Flow<List<UnidadEntity>>

    @Query("SELECT * FROM unidades WHERE id = :id")
    fun observarPorId(id: Long): Flow<UnidadEntity?>

    @Query("SELECT * FROM unidades WHERE ruta_id = :rutaId ORDER BY numero")
    fun observarDeRuta(rutaId: Long): Flow<List<UnidadEntity>>

    @Query("SELECT COUNT(*) FROM unidades WHERE numero = :numero AND id != :excluirId")
    suspend fun contarPorNumero(numero: String, excluirId: Long): Int

    @Query("SELECT COUNT(*) FROM unidades WHERE placa = :placa AND id != :excluirId")
    suspend fun contarPorPlaca(placa: String, excluirId: Long): Int

    @Query("SELECT COUNT(*) FROM unidades WHERE chofer_id = :choferId AND id != :excluirId")
    suspend fun contarPorChofer(choferId: Long, excluirId: Long): Int

    @Insert
    suspend fun insertar(unidad: UnidadEntity): Long

    @Insert
    suspend fun insertarTodas(unidades: List<UnidadEntity>)

    @Update
    suspend fun actualizar(unidad: UnidadEntity): Int

    @Query("DELETE FROM unidades WHERE id = :id")
    suspend fun eliminar(id: Long): Int
}

@Dao
interface ComentarioDao {
    @Query("SELECT * FROM comentarios WHERE (:rutaId IS NULL OR ruta_id = :rutaId) ORDER BY fecha_epoch_ms DESC")
    fun observar(rutaId: Long?): Flow<List<ComentarioEntity>>

    @Insert
    suspend fun insertar(comentario: ComentarioEntity): Long

    @Insert
    suspend fun insertarTodos(comentarios: List<ComentarioEntity>)
}

@Dao
interface CensuraDao {
    @Query("SELECT palabra FROM palabras_censuradas ORDER BY palabra")
    fun observar(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarTodas(palabras: List<PalabraCensuradaEntity>)
}
