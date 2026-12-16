package com.nuevacalifornia.rutas.testutil

import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.domain.model.Chofer
import com.nuevacalifornia.rutas.domain.model.Comentario
import com.nuevacalifornia.rutas.domain.model.Coordenada
import com.nuevacalifornia.rutas.domain.model.Horario
import com.nuevacalifornia.rutas.domain.model.Ruta
import com.nuevacalifornia.rutas.domain.model.Tarifa
import com.nuevacalifornia.rutas.domain.model.TipoTarifa
import com.nuevacalifornia.rutas.domain.model.Unidad
import com.nuevacalifornia.rutas.domain.repository.CensuraRepository
import com.nuevacalifornia.rutas.domain.repository.ChoferRepository
import com.nuevacalifornia.rutas.domain.repository.ComentarioRepository
import com.nuevacalifornia.rutas.domain.repository.HorarioRepository
import com.nuevacalifornia.rutas.domain.repository.RutaRepository
import com.nuevacalifornia.rutas.domain.repository.TarifaRepository
import com.nuevacalifornia.rutas.domain.repository.UnidadRepository
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Tabla en memoria: lo mínimo que necesitan los fakes de los repositorios del catálogo.
 * [fallaGuardar] permite simular un error del repositorio (por ejemplo, un duplicado).
 */
abstract class TablaFake<T : Any>(iniciales: List<T>) {
    protected val filas = MutableStateFlow(iniciales)
    var fallaGuardar: Throwable? = null
    val guardados = mutableListOf<T>()
    val eliminados = mutableListOf<Long>()

    protected abstract fun idDe(fila: T): Long
    protected abstract fun conId(fila: T, id: Long): T

    val actuales: List<T> get() = filas.value

    protected fun todas(): Flow<List<T>> = filas
    protected fun una(id: Long): Flow<T?> = filas.map { lista -> lista.firstOrNull { idDe(it) == id } }

    protected fun guardarFila(fila: T): Result<Long> {
        fallaGuardar?.let { return Result.failure(it) }
        guardados += fila
        val id = idDe(fila).takeIf { it != 0L } ?: ((filas.value.maxOfOrNull(::idDe) ?: 0L) + 1)
        filas.value = filas.value.filterNot { idDe(it) == id } + conId(fila, id)
        return Result.success(id)
    }

    protected fun eliminarFila(id: Long): Result<Unit> {
        if (filas.value.none { idDe(it) == id }) return Result.failure(ErrorDominio.NoEncontrado())
        eliminados += id
        filas.value = filas.value.filterNot { idDe(it) == id }
        return Result.success(Unit)
    }
}

class FakeRutaRepository(iniciales: List<Ruta> = RUTAS_PRUEBA) : TablaFake<Ruta>(iniciales), RutaRepository {
    override fun idDe(fila: Ruta) = fila.id
    override fun conId(fila: Ruta, id: Long) = fila.copy(id = id)
    override fun observarRutas() = todas()
    override fun observarRuta(id: Long) = una(id)
    override suspend fun guardar(ruta: Ruta) = guardarFila(ruta)
    override suspend fun eliminar(id: Long) = eliminarFila(id)
}

class FakeHorarioRepository(iniciales: List<Horario> = emptyList()) :
    TablaFake<Horario>(iniciales), HorarioRepository {
    override fun idDe(fila: Horario) = fila.id
    override fun conId(fila: Horario, id: Long) = fila.copy(id = id)
    override fun observarHorarios() = todas()
    override fun observarHorarioDeRuta(rutaId: Long) = filas.map { l -> l.firstOrNull { it.rutaId == rutaId } }
    override suspend fun guardar(horario: Horario) = guardarFila(horario)
    override suspend fun eliminar(id: Long) = eliminarFila(id)
}

class FakeTarifaRepository(iniciales: List<Tarifa> = emptyList()) : TablaFake<Tarifa>(iniciales), TarifaRepository {
    override fun idDe(fila: Tarifa) = fila.id
    override fun conId(fila: Tarifa, id: Long) = fila.copy(id = id)
    override fun observarTarifas(rutaId: Long?) = filas.map { l -> l.filter { rutaId == null || it.rutaId == rutaId } }
    override fun observarTarifa(id: Long) = una(id)
    override suspend fun guardar(tarifa: Tarifa) = guardarFila(tarifa)
    override suspend fun eliminar(id: Long) = eliminarFila(id)
}

class FakeChoferRepository(
    iniciales: List<Chofer> = CHOFERES_PRUEBA,
    private val unidades: FakeUnidadRepository? = null,
) : TablaFake<Chofer>(iniciales), ChoferRepository {
    override fun idDe(fila: Chofer) = fila.id
    override fun conId(fila: Chofer, id: Long) = fila.copy(id = id)
    override fun observarChoferes(filtroDni: String?) =
        filas.map { l -> l.filter { filtroDni == null || it.dni.startsWith(filtroDni) } }
    override fun observarChofer(id: Long) = una(id)
    override fun observarChoferesDisponibles() = filas.map { l ->
        val ocupados = unidades?.actuales.orEmpty().mapNotNull { it.choferId }.toSet()
        l.filter { it.id !in ocupados }
    }
    override suspend fun guardar(chofer: Chofer) = guardarFila(chofer)
    override suspend fun eliminar(id: Long) = eliminarFila(id)
}

class FakeUnidadRepository(iniciales: List<Unidad> = emptyList()) : TablaFake<Unidad>(iniciales), UnidadRepository {
    override fun idDe(fila: Unidad) = fila.id
    override fun conId(fila: Unidad, id: Long) = fila.copy(id = id)
    override fun observarUnidades(filtroNumero: String?) =
        filas.map { l -> l.filter { filtroNumero == null || it.numero.startsWith(filtroNumero) } }
    override fun observarUnidad(id: Long) = una(id)
    override fun observarUnidadesDeRuta(rutaId: Long) = filas.map { l -> l.filter { it.rutaId == rutaId } }
    override suspend fun guardar(unidad: Unidad) = guardarFila(unidad)
    override suspend fun eliminar(id: Long) = eliminarFila(id)
}

class FakeComentarioRepository(iniciales: List<Comentario> = emptyList()) : ComentarioRepository {
    private val filas = MutableStateFlow(iniciales)
    val publicados = mutableListOf<Comentario>()
    var fallaPublicar: Throwable? = null

    override fun observarComentarios(rutaId: Long?) =
        filas.map { l -> l.filter { rutaId == null || it.rutaId == rutaId } }
    override suspend fun publicar(comentario: Comentario): Result<Long> {
        fallaPublicar?.let { return Result.failure(it) }
        publicados += comentario
        val id = filas.value.size + 1L
        filas.value = filas.value + comentario.copy(id = id)
        return Result.success(id)
    }
}

class FakeCensuraRepository(palabras: List<String> = listOf("tonto", "idiota")) : CensuraRepository {
    private val filas = MutableStateFlow(palabras)
    override fun observarPalabras(): Flow<List<String>> = filas
}

// ---------- Datos de prueba ----------

private val TRAMO = listOf(Coordenada(-8.11, -79.03), Coordenada(-8.12, -79.02))

val RUTAS_PRUEBA = listOf(
    Ruta(1, "A", "Centro - Esperanza", "#2E7D32", TRAMO, TRAMO.reversed()),
    Ruta(2, "B", "Centro - Porvenir", "#1565C0", TRAMO, TRAMO.reversed()),
    Ruta(3, "C", "Centro - Alto Moche", "#EF6C00", TRAMO, TRAMO.reversed()),
)

val CHOFERES_PRUEBA = listOf(
    Chofer(1, "Juan", "Pérez", "40000001", "Q70000001", "A-IIIa"),
    Chofer(2, "Luis", "Ramos", "40000002", "Q70000002", "A-IIIb"),
    Chofer(3, "Ana", "Torres", "41000003", "Q70000003", "A-IIb"),
)

fun horario(id: Long, rutaId: Long) = Horario(id, rutaId, LocalTime.of(5, 0), LocalTime.of(22, 0), 10)

fun tarifa(id: Long, rutaId: Long, tipo: TipoTarifa, centimos: Int = 150) =
    Tarifa(id, rutaId, tipo, centimos, "Pasaje ${tipo.name.lowercase()}")
