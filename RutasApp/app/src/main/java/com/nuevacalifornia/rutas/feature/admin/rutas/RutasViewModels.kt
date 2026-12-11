package com.nuevacalifornia.rutas.feature.admin.rutas

import androidx.lifecycle.viewModelScope
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.core.ui.formulario.FormularioViewModel
import com.nuevacalifornia.rutas.core.ui.formulario.ListaGestionViewModel
import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.domain.model.Coordenada
import com.nuevacalifornia.rutas.domain.model.Ruta
import com.nuevacalifornia.rutas.domain.model.Sentido
import com.nuevacalifornia.rutas.domain.repository.ComentarioRepository
import com.nuevacalifornia.rutas.domain.repository.HorarioRepository
import com.nuevacalifornia.rutas.domain.repository.RutaRepository
import com.nuevacalifornia.rutas.domain.repository.TarifaRepository
import com.nuevacalifornia.rutas.domain.repository.UnidadRepository
import com.nuevacalifornia.rutas.domain.validacion.Validaciones
import com.nuevacalifornia.rutas.feature.admin.comun.Errores
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn

/** Colores que el administrador puede elegir (RNF: cada ruta con un color distinto en el mapa). */
val PALETA_RUTAS = listOf(
    "#2E7D32", "#1565C0", "#EF6C00", "#6A1B9A", "#C62828",
    "#00838F", "#AD1457", "#4E342E", "#F9A825", "#37474F",
)

// ---------- Lista (CU Gestionar rutas 14 y Eliminar ruta 17) ----------

/** Ruta con lo que se borra o libera al eliminarla (para avisarlo en la confirmación). */
data class RutaItem(
    val ruta: Ruta,
    val tieneHorario: Boolean,
    val tarifas: Int,
    val unidades: Int,
    val comentarios: Int,
)

data class RutasUiState(
    val cargando: Boolean = true,
    val rutas: List<RutaItem> = emptyList(),
    val aEliminar: RutaItem? = null,
)

private data class Dependencias(
    val conHorario: Set<Long> = emptySet(),
    val tarifas: Map<Long, Int> = emptyMap(),
    val unidades: Map<Long, Int> = emptyMap(),
    val comentarios: Map<Long, Int> = emptyMap(),
)

@HiltViewModel
class RutasViewModel @Inject constructor(
    private val rutaRepository: RutaRepository,
    horarioRepository: HorarioRepository,
    tarifaRepository: TarifaRepository,
    unidadRepository: UnidadRepository,
    comentarioRepository: ComentarioRepository,
) : ListaGestionViewModel<RutaItem>() {

    private val dependencias = combine(
        horarioRepository.observarHorarios(),
        tarifaRepository.observarTarifas(),
        unidadRepository.observarUnidades(),
        comentarioRepository.observarComentarios(),
    ) { horarios, tarifas, unidades, comentarios ->
        Dependencias(
            conHorario = horarios.map { it.rutaId }.toSet(),
            tarifas = tarifas.groupingBy { it.rutaId }.eachCount(),
            unidades = unidades.mapNotNull { it.rutaId }.groupingBy { it }.eachCount(),
            comentarios = comentarios.groupingBy { it.rutaId }.eachCount(),
        )
    }

    val estado: StateFlow<RutasUiState> = combine(
        rutaRepository.observarRutas(),
        dependencias,
        aEliminar,
    ) { rutas, dep, eliminar ->
        RutasUiState(
            cargando = false,
            rutas = rutas.map {
                RutaItem(
                    ruta = it,
                    tieneHorario = it.id in dep.conHorario,
                    tarifas = dep.tarifas[it.id] ?: 0,
                    unidades = dep.unidades[it.id] ?: 0,
                    comentarios = dep.comentarios[it.id] ?: 0,
                )
            },
            aEliminar = eliminar,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RutasUiState())

    /**
     * La base borra en cascada el horario, las tarifas y los comentarios de la ruta, y deja sus
     * unidades sin ruta (D11, F2.7). Todo ocurre en una sola operación, así que no quedan datos huérfanos.
     */
    override suspend fun eliminar(elemento: RutaItem): Result<Unit> = rutaRepository.eliminar(elemento.ruta.id)
}

// ---------- Formulario (CU Agregar ruta 15 y Modificar ruta 16) ----------

data class RutaDatos(
    val letra: String = "",
    val nombre: String = "",
    val color: String? = null,
    val ida: List<Coordenada> = emptyList(),
    val vuelta: List<Coordenada> = emptyList(),
) {
    fun puntos(sentido: Sentido) = if (sentido == Sentido.IDA) ida else vuelta

    fun conPuntos(sentido: Sentido, puntos: List<Coordenada>) =
        if (sentido == Sentido.IDA) copy(ida = puntos) else copy(vuelta = puntos)
}

enum class CampoRuta { LETRA, NOMBRE, COLOR, IDA, VUELTA }

sealed interface RutaEvento {
    data class Letra(val valor: String) : RutaEvento
    data class Nombre(val valor: String) : RutaEvento
    data class Color(val hex: String) : RutaEvento
    data class CambiarSentido(val sentido: Sentido) : RutaEvento
    data class AgregarPunto(val punto: Coordenada) : RutaEvento
    data object DeshacerPunto : RutaEvento
    data object VaciarPuntos : RutaEvento
    data object VueltaIgualIdaInvertida : RutaEvento
}

@HiltViewModel(assistedFactory = RutaFormViewModel.Factory::class)
class RutaFormViewModel @AssistedInject constructor(
    @Assisted id: Long?,
    private val rutaRepository: RutaRepository,
) : FormularioViewModel<RutaDatos, CampoRuta>(id, RutaDatos()) {

    /** Sentido en el que se agregan los puntos tocados en el mapa (no forma parte de los datos). */
    private val _sentido = MutableStateFlow(Sentido.IDA)
    val sentido: StateFlow<Sentido> = _sentido.asStateFlow()

    init {
        iniciar()
    }

    fun onEvento(evento: RutaEvento) {
        val actual = _sentido.value
        val campoActual = if (actual == Sentido.IDA) CampoRuta.IDA else CampoRuta.VUELTA
        when (evento) {
            is RutaEvento.Letra -> editar(CampoRuta.LETRA) {
                it.copy(letra = evento.valor.filter(Char::isLetter).uppercase().take(2))
            }
            is RutaEvento.Nombre -> editar(CampoRuta.NOMBRE) {
                it.copy(nombre = evento.valor.take(Validaciones.LONGITUD_MAXIMA_TEXTO_CORTO))
            }
            is RutaEvento.Color -> editar(CampoRuta.COLOR) { it.copy(color = evento.hex) }
            is RutaEvento.CambiarSentido -> _sentido.value = evento.sentido
            is RutaEvento.AgregarPunto -> editar(campoActual) { datos ->
                val puntos = datos.puntos(actual)
                if (puntos.size >= Validaciones.MAX_PUNTOS_RECORRIDO) datos else datos.conPuntos(actual, puntos + evento.punto)
            }
            RutaEvento.DeshacerPunto -> editar(campoActual) { it.conPuntos(actual, it.puntos(actual).dropLast(1)) }
            RutaEvento.VaciarPuntos -> editar(campoActual) { it.conPuntos(actual, emptyList()) }
            RutaEvento.VueltaIgualIdaInvertida -> editar(CampoRuta.VUELTA) { it.copy(vuelta = it.ida.reversed()) }
        }
    }

    override suspend fun cargar(id: Long): RutaDatos? = rutaRepository.observarRuta(id).first()?.let {
        RutaDatos(it.letra, it.nombre, it.colorHex, it.recorridoIda, it.recorridoVuelta)
    }

    override fun validar(datos: RutaDatos): Map<CampoRuta, UiText> = buildMap {
        Errores.formato(datos.letra, Validaciones::esLetraRutaValida, R.string.error_letra_ruta)?.let {
            put(CampoRuta.LETRA, it)
        }
        Errores.texto(datos.nombre, min = 3)?.let { put(CampoRuta.NOMBRE, it) }
        if (datos.color == null || !Validaciones.esColorHexValido(datos.color)) put(CampoRuta.COLOR, Errores.seleccion)
        val minimo = UiText.de(R.string.error_puntos_insuficientes, Validaciones.MIN_PUNTOS_RECORRIDO)
        if (datos.ida.size < Validaciones.MIN_PUNTOS_RECORRIDO) put(CampoRuta.IDA, minimo)
        if (datos.vuelta.size < Validaciones.MIN_PUNTOS_RECORRIDO) put(CampoRuta.VUELTA, minimo)
    }

    override suspend fun persistir(id: Long?, datos: RutaDatos): Result<Long> = rutaRepository.guardar(
        Ruta(
            id = id ?: 0,
            letra = datos.letra,
            nombre = datos.nombre.trim(),
            colorHex = checkNotNull(datos.color).uppercase(),
            recorridoIda = datos.ida,
            recorridoVuelta = datos.vuelta,
        ),
    )

    override fun campoDeError(error: Throwable): CampoRuta? =
        if ((error as? ErrorDominio.Duplicado)?.campo == ErrorDominio.Campo.LETRA_RUTA) CampoRuta.LETRA else null

    @AssistedFactory
    interface Factory {
        fun create(id: Long?): RutaFormViewModel
    }
}
