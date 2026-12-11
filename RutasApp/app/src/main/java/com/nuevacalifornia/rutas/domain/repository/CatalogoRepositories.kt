package com.nuevacalifornia.rutas.domain.repository

import com.nuevacalifornia.rutas.domain.model.Chofer
import com.nuevacalifornia.rutas.domain.model.Comentario
import com.nuevacalifornia.rutas.domain.model.Horario
import com.nuevacalifornia.rutas.domain.model.Ruta
import com.nuevacalifornia.rutas.domain.model.Tarifa
import com.nuevacalifornia.rutas.domain.model.Unidad
import kotlinx.coroutines.flow.Flow

/*
 * Contratos de datos del catálogo de la empresa.
 * Lecturas: Flow (la fuente de verdad local emite cada cambio).
 * Escrituras: suspend + Result; los errores esperables son `ErrorDominio`.
 * `guardar` crea si id == 0 y actualiza en otro caso; devuelve el id.
 */

interface RutaRepository {
    fun observarRutas(): Flow<List<Ruta>>
    fun observarRuta(id: Long): Flow<Ruta?>
    suspend fun guardar(ruta: Ruta): Result<Long>
    suspend fun eliminar(id: Long): Result<Unit>
}

interface HorarioRepository {
    fun observarHorarios(): Flow<List<Horario>>
    fun observarHorarioDeRuta(rutaId: Long): Flow<Horario?>
    suspend fun guardar(horario: Horario): Result<Long>
    suspend fun eliminar(id: Long): Result<Unit>
}

interface TarifaRepository {
    /** Si [rutaId] es nulo, devuelve las tarifas de todas las rutas. */
    fun observarTarifas(rutaId: Long? = null): Flow<List<Tarifa>>
    fun observarTarifa(id: Long): Flow<Tarifa?>
    suspend fun guardar(tarifa: Tarifa): Result<Long>
    suspend fun eliminar(id: Long): Result<Unit>
}

interface ChoferRepository {
    /** [filtroDni] filtra por DNI que empiece con el texto dado. */
    fun observarChoferes(filtroDni: String? = null): Flow<List<Chofer>>
    fun observarChofer(id: Long): Flow<Chofer?>
    /** Choferes sin unidad asignada (D10). */
    fun observarChoferesDisponibles(): Flow<List<Chofer>>
    suspend fun guardar(chofer: Chofer): Result<Long>
    suspend fun eliminar(id: Long): Result<Unit>
}

interface UnidadRepository {
    /** [filtroNumero] filtra por número de unidad que empiece con el texto dado. */
    fun observarUnidades(filtroNumero: String? = null): Flow<List<Unidad>>
    fun observarUnidad(id: Long): Flow<Unidad?>
    fun observarUnidadesDeRuta(rutaId: Long): Flow<List<Unidad>>
    suspend fun guardar(unidad: Unidad): Result<Long>
    suspend fun eliminar(id: Long): Result<Unit>
}

interface ComentarioRepository {
    /** Más recientes primero. Si [rutaId] es nulo, devuelve todos. */
    fun observarComentarios(rutaId: Long? = null): Flow<List<Comentario>>
    suspend fun publicar(comentario: Comentario): Result<Long>
}

/** Lista de palabras censuradas (D14: fija, viene del seed). */
interface CensuraRepository {
    fun observarPalabras(): Flow<List<String>>
}
