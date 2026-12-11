package com.nuevacalifornia.rutas.data.repository

import androidx.room3.withWriteTransaction
import com.nuevacalifornia.rutas.data.local.RutasDatabase
import com.nuevacalifornia.rutas.data.local.dao.CensuraDao
import com.nuevacalifornia.rutas.data.local.dao.ChoferDao
import com.nuevacalifornia.rutas.data.local.dao.ComentarioDao
import com.nuevacalifornia.rutas.data.local.dao.HorarioDao
import com.nuevacalifornia.rutas.data.local.dao.TarifaDao
import com.nuevacalifornia.rutas.data.local.dao.UnidadDao
import com.nuevacalifornia.rutas.data.mapper.aDominio
import com.nuevacalifornia.rutas.data.mapper.aEntidad
import com.nuevacalifornia.rutas.data.mapper.puntosAEntidades
import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.domain.error.ErrorDominio.Campo
import com.nuevacalifornia.rutas.domain.model.Chofer
import com.nuevacalifornia.rutas.domain.model.Comentario
import com.nuevacalifornia.rutas.domain.model.Horario
import com.nuevacalifornia.rutas.domain.model.Ruta
import com.nuevacalifornia.rutas.domain.model.Tarifa
import com.nuevacalifornia.rutas.domain.model.Unidad
import com.nuevacalifornia.rutas.domain.repository.CensuraRepository
import com.nuevacalifornia.rutas.domain.repository.ChoferRepository
import com.nuevacalifornia.rutas.domain.repository.ComentarioRepository
import com.nuevacalifornia.rutas.domain.repository.HorarioRepository
import com.nuevacalifornia.rutas.domain.repository.RutaRepository
import com.nuevacalifornia.rutas.domain.repository.TarifaRepository
import com.nuevacalifornia.rutas.domain.repository.UnidadRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/*
 * Repositorios del catálogo en modo simulado (Room). Antes de escribir se comprueban las reglas
 * de unicidad para devolver un `ErrorDominio.Duplicado` claro; los índices únicos de la base
 * siguen siendo la última línea de defensa. Cada escritura con comprobación previa corre en
 * una transacción para que nadie se cuele entre la comprobación y la escritura.
 */

private fun noEncontradoSiCero(filas: Int) {
    if (filas == 0) throw ErrorDominio.NoEncontrado()
}

@Singleton
class DefaultRutaRepository @Inject constructor(
    private val db: RutasDatabase,
) : RutaRepository {
    private val dao get() = db.rutaDao()

    override fun observarRutas(): Flow<List<Ruta>> = dao.observarTodas().map { lista -> lista.map { it.aDominio() } }

    override fun observarRuta(id: Long): Flow<Ruta?> = dao.observar(id).map { it?.aDominio() }

    override suspend fun guardar(ruta: Ruta): Result<Long> = resultado {
        db.withWriteTransaction {
            if (dao.contarPorLetra(ruta.letra, ruta.id) > 0) throw ErrorDominio.Duplicado(Campo.LETRA_RUTA)
            val id = if (ruta.id == 0L) {
                dao.insertar(ruta.aEntidad())
            } else {
                noEncontradoSiCero(dao.actualizar(ruta.aEntidad()))
                ruta.id
            }
            // El recorrido se reemplaza completo: es más simple y seguro que calcular diferencias.
            dao.eliminarPuntos(id)
            dao.insertarPuntos(ruta.puntosAEntidades(id))
            id
        }
    }

    override suspend fun eliminar(id: Long): Result<Unit> = resultado { noEncontradoSiCero(dao.eliminar(id)) }
}

@Singleton
class DefaultHorarioRepository @Inject constructor(
    private val db: RutasDatabase,
    private val dao: HorarioDao,
) : HorarioRepository {
    override fun observarHorarios(): Flow<List<Horario>> = dao.observarTodos().map { lista -> lista.map { it.aDominio() } }

    override fun observarHorarioDeRuta(rutaId: Long): Flow<Horario?> = dao.observarDeRuta(rutaId).map { it?.aDominio() }

    override suspend fun guardar(horario: Horario): Result<Long> = resultado {
        db.withWriteTransaction {
            if (dao.contarDeRuta(horario.rutaId, horario.id) > 0) throw ErrorDominio.Duplicado(Campo.HORARIO_RUTA)
            if (horario.id == 0L) {
                dao.insertar(horario.aEntidad())
            } else {
                noEncontradoSiCero(dao.actualizar(horario.aEntidad()))
                horario.id
            }
        }
    }

    override suspend fun eliminar(id: Long): Result<Unit> = resultado { noEncontradoSiCero(dao.eliminar(id)) }
}

@Singleton
class DefaultTarifaRepository @Inject constructor(
    private val db: RutasDatabase,
    private val dao: TarifaDao,
) : TarifaRepository {
    override fun observarTarifas(rutaId: Long?): Flow<List<Tarifa>> =
        (if (rutaId == null) dao.observarTodas() else dao.observarDeRuta(rutaId))
            .map { lista -> lista.map { it.aDominio() } }

    override fun observarTarifa(id: Long): Flow<Tarifa?> = dao.observar(id).map { it?.aDominio() }

    override suspend fun guardar(tarifa: Tarifa): Result<Long> = resultado {
        db.withWriteTransaction {
            if (dao.contarTipoEnRuta(tarifa.rutaId, tarifa.tipo.name, tarifa.id) > 0) {
                throw ErrorDominio.Duplicado(Campo.TIPO_TARIFA)
            }
            if (tarifa.id == 0L) {
                dao.insertar(tarifa.aEntidad())
            } else {
                noEncontradoSiCero(dao.actualizar(tarifa.aEntidad()))
                tarifa.id
            }
        }
    }

    override suspend fun eliminar(id: Long): Result<Unit> = resultado { noEncontradoSiCero(dao.eliminar(id)) }
}

@Singleton
class DefaultChoferRepository @Inject constructor(
    private val db: RutasDatabase,
    private val dao: ChoferDao,
) : ChoferRepository {
    override fun observarChoferes(filtroDni: String?): Flow<List<Chofer>> =
        dao.observar(filtroDni?.trim()?.takeIf { it.isNotEmpty() }).map { lista -> lista.map { it.aDominio() } }

    override fun observarChofer(id: Long): Flow<Chofer?> = dao.observarPorId(id).map { it?.aDominio() }

    override fun observarChoferesDisponibles(): Flow<List<Chofer>> =
        dao.observarDisponibles().map { lista -> lista.map { it.aDominio() } }

    override suspend fun guardar(chofer: Chofer): Result<Long> = resultado {
        db.withWriteTransaction {
            if (dao.contarPorDni(chofer.dni, chofer.id) > 0) throw ErrorDominio.Duplicado(Campo.DNI)
            if (dao.contarPorLicencia(chofer.numeroLicencia, chofer.id) > 0) {
                throw ErrorDominio.Duplicado(Campo.LICENCIA)
            }
            if (chofer.id == 0L) {
                dao.insertar(chofer.aEntidad())
            } else {
                noEncontradoSiCero(dao.actualizar(chofer.aEntidad()))
                chofer.id
            }
        }
    }

    override suspend fun eliminar(id: Long): Result<Unit> = resultado { noEncontradoSiCero(dao.eliminar(id)) }
}

@Singleton
class DefaultUnidadRepository @Inject constructor(
    private val db: RutasDatabase,
    private val dao: UnidadDao,
) : UnidadRepository {
    override fun observarUnidades(filtroNumero: String?): Flow<List<Unidad>> =
        dao.observar(filtroNumero?.trim()?.takeIf { it.isNotEmpty() }).map { lista -> lista.map { it.aDominio() } }

    override fun observarUnidad(id: Long): Flow<Unidad?> = dao.observarPorId(id).map { it?.aDominio() }

    override fun observarUnidadesDeRuta(rutaId: Long): Flow<List<Unidad>> =
        dao.observarDeRuta(rutaId).map { lista -> lista.map { it.aDominio() } }

    override suspend fun guardar(unidad: Unidad): Result<Long> = resultado {
        db.withWriteTransaction {
            if (dao.contarPorNumero(unidad.numero, unidad.id) > 0) throw ErrorDominio.Duplicado(Campo.NUMERO_UNIDAD)
            if (dao.contarPorPlaca(unidad.placa, unidad.id) > 0) throw ErrorDominio.Duplicado(Campo.PLACA)
            val choferId = unidad.choferId
            if (choferId != null && dao.contarPorChofer(choferId, unidad.id) > 0) {
                throw ErrorDominio.Duplicado(Campo.CHOFER_ASIGNADO)
            }
            if (unidad.id == 0L) {
                dao.insertar(unidad.aEntidad())
            } else {
                noEncontradoSiCero(dao.actualizar(unidad.aEntidad()))
                unidad.id
            }
        }
    }

    override suspend fun eliminar(id: Long): Result<Unit> = resultado { noEncontradoSiCero(dao.eliminar(id)) }
}

@Singleton
class DefaultComentarioRepository @Inject constructor(
    private val dao: ComentarioDao,
) : ComentarioRepository {
    override fun observarComentarios(rutaId: Long?): Flow<List<Comentario>> =
        dao.observar(rutaId).map { lista -> lista.map { it.aDominio() } }

    override suspend fun publicar(comentario: Comentario): Result<Long> = resultado {
        val texto = comentario.texto.trim()
        require(texto.isNotEmpty() && texto.length <= Comentario.MAX_CARACTERES) { "Texto de comentario inválido" }
        dao.insertar(comentario.copy(id = 0, texto = texto).aEntidad())
    }
}

@Singleton
class DefaultCensuraRepository @Inject constructor(
    private val dao: CensuraDao,
) : CensuraRepository {
    override fun observarPalabras(): Flow<List<String>> = dao.observar()
}
