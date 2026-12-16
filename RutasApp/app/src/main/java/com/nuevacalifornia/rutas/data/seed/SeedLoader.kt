package com.nuevacalifornia.rutas.data.seed

import android.content.Context
import android.util.Log
import androidx.room3.withWriteTransaction
import com.nuevacalifornia.rutas.core.di.IoDispatcher
import com.nuevacalifornia.rutas.data.local.RutasDatabase
import com.nuevacalifornia.rutas.data.local.entity.ChoferEntity
import com.nuevacalifornia.rutas.data.local.entity.ComentarioEntity
import com.nuevacalifornia.rutas.data.local.entity.HorarioEntity
import com.nuevacalifornia.rutas.data.local.entity.PalabraCensuradaEntity
import com.nuevacalifornia.rutas.data.local.entity.PuntoRutaEntity
import com.nuevacalifornia.rutas.data.local.entity.RutaEntity
import com.nuevacalifornia.rutas.data.local.entity.TarifaEntity
import com.nuevacalifornia.rutas.data.local.entity.UnidadEntity
import com.nuevacalifornia.rutas.data.local.entity.UsuarioEntity
import com.nuevacalifornia.rutas.data.mapper.horaAMinutos
import com.nuevacalifornia.rutas.data.seguridad.HasherContrasena
import com.nuevacalifornia.rutas.domain.model.Rol
import com.nuevacalifornia.rutas.domain.model.Sentido
import com.nuevacalifornia.rutas.domain.model.TipoTarifa
import com.nuevacalifornia.rutas.domain.model.Usuario
import com.nuevacalifornia.rutas.domain.validacion.Validaciones
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.FileNotFoundException
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Carga los datos semilla en Room la primera vez que se abre la app (D8, plan §5.1).
 *
 * - `assets/seed/` (todas las variantes): rutas, horarios, tarifas, choferes, unidades y censura.
 * - `src/debug/assets/seed/` (solo debug): usuarios y comentarios de demostración. Así una
 *   versión release nunca incluye cuentas de prueba con contraseñas conocidas.
 *
 * Es idempotente: si ya hay datos, no hace nada.
 */
@Singleton
class SeedLoader @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val db: RutasDatabase,
    private val hasher: HasherContrasena,
    private val json: Json,
    @param:IoDispatcher private val io: CoroutineDispatcher,
) : CargaInicial {
    private val mutex = Mutex()

    @Volatile
    private var cargado = false

    override suspend fun asegurarCargado() {
        if (cargado) return
        mutex.withLock {
            if (cargado) return
            withContext(io) {
                if (db.rutaDao().contar() == 0) cargarCatalogo()
                if (db.usuarioDao().contar() == 0) cargarDemo()
            }
            cargado = true
        }
    }

    private suspend fun cargarCatalogo() {
        val rutas = leer<List<RutaSeed>>("seed/rutas.json") ?: return
        val horarios = leer<List<HorarioSeed>>("seed/horarios.json").orEmpty()
        val tarifas = leer<List<TarifaSeed>>("seed/tarifas.json").orEmpty()
        val choferes = leer<List<ChoferSeed>>("seed/choferes.json").orEmpty()
        val unidades = leer<List<UnidadSeed>>("seed/unidades.json").orEmpty()
        val censura = leer<List<String>>("seed/censura.json").orEmpty()

        db.withWriteTransaction {
            val rutaDao = db.rutaDao()
            rutas.forEach { r ->
                rutaDao.insertar(RutaEntity(id = r.id, letra = r.letra, nombre = r.nombre, colorHex = r.color))
                val vuelta = r.vuelta ?: r.ida.reversed()
                rutaDao.insertarPuntos(puntos(r.id, Sentido.IDA, r.ida) + puntos(r.id, Sentido.VUELTA, vuelta))
            }
            db.horarioDao().insertarTodos(
                horarios.map {
                    HorarioEntity(
                        rutaId = it.rutaId,
                        primerBusMinutos = horaAMinutos(LocalTime.parse(it.primerBus)),
                        ultimoBusMinutos = horaAMinutos(LocalTime.parse(it.ultimoBus)),
                        frecuenciaMinutos = it.frecuenciaMin,
                    )
                },
            )
            db.tarifaDao().insertarTodas(
                tarifas.map {
                    TarifaEntity(
                        rutaId = it.rutaId,
                        tipo = TipoTarifa.valueOf(it.tipo).name,
                        precioCentimos = it.precioCentimos,
                        descripcion = it.descripcion,
                        restriccion = it.restriccion,
                    )
                },
            )
            db.choferDao().insertarTodos(
                choferes.map {
                    ChoferEntity(
                        id = it.id,
                        nombre = it.nombre,
                        apellido = it.apellido,
                        dni = it.dni,
                        numeroLicencia = it.licencia,
                        categoriaLicencia = it.categoria,
                    )
                },
            )
            db.unidadDao().insertarTodas(
                unidades.map {
                    UnidadEntity(
                        numero = it.numero,
                        placa = it.placa,
                        capacidad = it.capacidad,
                        rutaId = it.rutaId,
                        choferId = it.choferId,
                    )
                },
            )
            db.censuraDao().insertarTodas(censura.map { PalabraCensuradaEntity(it.trim().lowercase()) })
        }
        Log.i(TAG, "Seed de catálogo cargado: ${rutas.size} rutas")
    }

    private suspend fun cargarDemo() {
        val usuarios = leer<List<UsuarioSeed>>("seed/usuarios_demo.json") ?: return
        val comentarios = leer<List<ComentarioSeed>>("seed/comentarios_demo.json").orEmpty()
        // El hash es costoso: se calcula fuera de la transacción.
        val entidades = usuarios.map {
            UsuarioEntity(
                nombre = it.nombre,
                apellido = it.apellido,
                correo = Validaciones.normalizarCorreo(it.correo),
                celular = it.celular,
                rol = Rol.valueOf(it.rol).name,
                fotoUri = null,
                hashContrasena = hasher.hashear(it.contrasena),
            )
        }
        val ahora = Instant.now()
        db.withWriteTransaction {
            val idsPorCorreo = entidades.associate { it.correo to db.usuarioDao().insertar(it) }
            val nombrePorCorreo = entidades.associate { it.correo to Usuario.nombrePublico(it.nombre, it.apellido) }
            db.comentarioDao().insertarTodos(
                comentarios.mapNotNull { c ->
                    val correo = Validaciones.normalizarCorreo(c.correoAutor)
                    val usuarioId = idsPorCorreo[correo] ?: return@mapNotNull null
                    ComentarioEntity(
                        rutaId = c.rutaId,
                        usuarioId = usuarioId,
                        autor = nombrePorCorreo.getValue(correo),
                        texto = c.texto.take(500),
                        fechaEpochMs = ahora.minus(Duration.ofMinutes(c.haceMinutos)).toEpochMilli(),
                    )
                },
            )
        }
        Log.i(TAG, "Seed de demostración cargado: ${usuarios.size} usuarios")
    }

    private fun puntos(rutaId: Long, sentido: Sentido, coordenadas: List<List<Double>>) =
        coordenadas.mapIndexed { orden, (lat, lng) ->
            PuntoRutaEntity(rutaId = rutaId, sentido = sentido.name, orden = orden, latitud = lat, longitud = lng)
        }

    /** Devuelve null si el archivo no existe (por ejemplo, los datos demo en release). */
    private inline fun <reified T> leer(ruta: String): T? = try {
        val texto = context.assets.open(ruta).bufferedReader().use { it.readText() }
        json.decodeFromString<T>(texto)
    } catch (_: FileNotFoundException) {
        null
    }

    private companion object {
        const val TAG = "SeedLoader"
    }
}
