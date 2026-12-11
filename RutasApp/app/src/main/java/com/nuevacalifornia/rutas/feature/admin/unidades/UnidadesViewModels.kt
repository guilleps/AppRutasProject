package com.nuevacalifornia.rutas.feature.admin.unidades

import androidx.lifecycle.viewModelScope
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.core.ui.formulario.FormularioViewModel
import com.nuevacalifornia.rutas.core.ui.formulario.ListaGestionViewModel
import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.domain.model.Chofer
import com.nuevacalifornia.rutas.domain.model.Ruta
import com.nuevacalifornia.rutas.domain.model.Unidad
import com.nuevacalifornia.rutas.domain.repository.ChoferRepository
import com.nuevacalifornia.rutas.domain.repository.RutaRepository
import com.nuevacalifornia.rutas.domain.repository.UnidadRepository
import com.nuevacalifornia.rutas.domain.validacion.Validaciones
import com.nuevacalifornia.rutas.feature.admin.comun.Errores
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

// ---------- Lista (CU Gestionar unidades 22 y Visualizar unidades 26) ----------

data class UnidadItem(val unidad: Unidad, val letraRuta: String?, val nombreChofer: String?)

data class UnidadesUiState(
    val cargando: Boolean = true,
    val busqueda: String = "",
    val unidades: List<UnidadItem> = emptyList(),
    val aEliminar: UnidadItem? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class UnidadesViewModel @Inject constructor(
    private val unidadRepository: UnidadRepository,
    rutaRepository: RutaRepository,
    choferRepository: ChoferRepository,
) : ListaGestionViewModel<UnidadItem>() {

    private val busqueda = MutableStateFlow("")

    val estado: StateFlow<UnidadesUiState> = combine(
        busqueda.flatMapLatest { unidadRepository.observarUnidades(it.ifBlank { null }) },
        rutaRepository.observarRutas(),
        choferRepository.observarChoferes(),
        busqueda,
        aEliminar,
    ) { unidades, rutas, choferes, texto, eliminar ->
        val letras = rutas.associate { it.id to it.letra }
        val nombres = choferes.associate { it.id to it.nombreCompleto }
        UnidadesUiState(
            cargando = false,
            busqueda = texto,
            unidades = unidades.map { UnidadItem(it, letras[it.rutaId], nombres[it.choferId]) },
            aEliminar = eliminar,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UnidadesUiState())

    fun buscar(numero: String) {
        busqueda.value = numero.filter(Char::isDigit).take(4)
    }

    /** CU Eliminar unidades: su conductor queda disponible (D10, se calcula). */
    override suspend fun eliminar(elemento: UnidadItem): Result<Unit> = unidadRepository.eliminar(elemento.unidad.id)
}

// ---------- Formulario (CU Agregar unidades 23 y Modificar unidades 24) ----------

data class UnidadDatos(
    val numero: String = "",
    val placa: String = "",
    val capacidad: String = "",
    val rutaId: Long? = null,
    val choferId: Long? = null,
)

enum class CampoUnidad { NUMERO, PLACA, CAPACIDAD, RUTA, CHOFER }

data class UnidadOpciones(
    val rutas: List<Ruta> = emptyList(),
    /** Conductores sin unidad, más el que ya maneja esta unidad. */
    val choferesDisponibles: List<Chofer> = emptyList(),
    val busquedaChofer: String = "",
) {
    /** Resultado de buscar por DNI entre los disponibles (máximo 5 para no saturar la pantalla). */
    val resultadosBusqueda: List<Chofer>
        get() = if (busquedaChofer.isEmpty()) {
            emptyList()
        } else {
            choferesDisponibles.filter { it.dni.startsWith(busquedaChofer) }.take(5)
        }
}

sealed interface UnidadEvento {
    data class Numero(val valor: String) : UnidadEvento
    data class Placa(val valor: String) : UnidadEvento
    data class Capacidad(val valor: String) : UnidadEvento
    data class Ruta(val id: Long) : UnidadEvento
    data class BuscarChofer(val dni: String) : UnidadEvento
    data class ElegirChofer(val id: Long) : UnidadEvento
    data object QuitarChofer : UnidadEvento
}

@HiltViewModel(assistedFactory = UnidadFormViewModel.Factory::class)
class UnidadFormViewModel @AssistedInject constructor(
    @Assisted private val id: Long?,
    rutaRepository: RutaRepository,
    choferRepository: ChoferRepository,
    private val unidadRepository: UnidadRepository,
) : FormularioViewModel<UnidadDatos, CampoUnidad>(id, UnidadDatos()) {

    private val busquedaChofer = MutableStateFlow("")

    val opciones: StateFlow<UnidadOpciones> = combine(
        rutaRepository.observarRutas(),
        choferRepository.observarChoferes(),
        unidadRepository.observarUnidades(),
        busquedaChofer,
    ) { rutas, choferes, unidades, busqueda ->
        val ocupados = unidades.filter { it.id != id }.mapNotNull { it.choferId }.toSet()
        UnidadOpciones(
            rutas = rutas,
            choferesDisponibles = choferes.filter { it.id !in ocupados },
            busquedaChofer = busqueda,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, UnidadOpciones())

    init {
        iniciar()
    }

    fun onEvento(evento: UnidadEvento) {
        when (evento) {
            is UnidadEvento.Numero -> editar(CampoUnidad.NUMERO) {
                it.copy(numero = evento.valor.filter(Char::isDigit).take(4))
            }
            is UnidadEvento.Placa -> editar(CampoUnidad.PLACA) {
                it.copy(placa = evento.valor.uppercase().filter { c -> c.isLetterOrDigit() || c == '-' }.take(7))
            }
            is UnidadEvento.Capacidad -> editar(CampoUnidad.CAPACIDAD) {
                it.copy(capacidad = evento.valor.filter(Char::isDigit).take(3))
            }
            is UnidadEvento.Ruta -> editar(CampoUnidad.RUTA) { it.copy(rutaId = evento.id) }
            is UnidadEvento.BuscarChofer -> busquedaChofer.value = evento.dni.filter(Char::isDigit).take(8)
            is UnidadEvento.ElegirChofer -> {
                busquedaChofer.value = ""
                editar(CampoUnidad.CHOFER) { it.copy(choferId = evento.id) }
            }
            UnidadEvento.QuitarChofer -> editar(CampoUnidad.CHOFER) { it.copy(choferId = null) }
        }
    }

    override suspend fun cargar(id: Long): UnidadDatos? = unidadRepository.observarUnidad(id).first()?.let {
        UnidadDatos(it.numero, it.placa, it.capacidad.toString(), it.rutaId, it.choferId)
    }

    override fun validar(datos: UnidadDatos): Map<CampoUnidad, UiText> = buildMap {
        Errores.formato(datos.numero, Validaciones::esNumeroUnidadValido, R.string.error_numero_unidad)?.let {
            put(CampoUnidad.NUMERO, it)
        }
        Errores.formato(datos.placa, Validaciones::esPlacaValida, R.string.error_placa)?.let { put(CampoUnidad.PLACA, it) }
        Errores.entero(datos.capacidad, Validaciones.RANGO_CAPACIDAD)?.let { put(CampoUnidad.CAPACIDAD, it) }
        // Flujos alternos 7.1 y 8.1: sin conductor o sin ruta no se puede guardar.
        if (datos.rutaId == null) put(CampoUnidad.RUTA, Errores.seleccion)
        if (datos.choferId == null) put(CampoUnidad.CHOFER, Errores.seleccion)
    }

    override suspend fun persistir(id: Long?, datos: UnidadDatos): Result<Long> = unidadRepository.guardar(
        Unidad(
            id = id ?: 0,
            numero = datos.numero,
            placa = datos.placa,
            capacidad = datos.capacidad.toInt(),
            rutaId = datos.rutaId,
            choferId = datos.choferId,
        ),
    )

    override fun campoDeError(error: Throwable): CampoUnidad? = when ((error as? ErrorDominio.Duplicado)?.campo) {
        ErrorDominio.Campo.NUMERO_UNIDAD -> CampoUnidad.NUMERO
        ErrorDominio.Campo.PLACA -> CampoUnidad.PLACA
        ErrorDominio.Campo.CHOFER_ASIGNADO -> CampoUnidad.CHOFER
        else -> null
    }

    @AssistedFactory
    interface Factory {
        fun create(id: Long?): UnidadFormViewModel
    }
}
