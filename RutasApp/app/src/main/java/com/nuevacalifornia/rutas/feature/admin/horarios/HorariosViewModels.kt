package com.nuevacalifornia.rutas.feature.admin.horarios

import androidx.lifecycle.viewModelScope
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.core.ui.formulario.FormularioViewModel
import com.nuevacalifornia.rutas.core.ui.formulario.ListaGestionViewModel
import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.domain.model.Horario
import com.nuevacalifornia.rutas.domain.model.Ruta
import com.nuevacalifornia.rutas.domain.repository.HorarioRepository
import com.nuevacalifornia.rutas.domain.repository.RutaRepository
import com.nuevacalifornia.rutas.domain.validacion.Validaciones
import com.nuevacalifornia.rutas.feature.admin.comun.Errores
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn

// ---------- Lista (CU Gestionar horarios, 18) ----------

data class HorarioItem(val horario: Horario, val letraRuta: String, val nombreRuta: String)

data class HorariosUiState(
    val cargando: Boolean = true,
    val horarios: List<HorarioItem> = emptyList(),
    val aEliminar: HorarioItem? = null,
)

@HiltViewModel
class HorariosViewModel @Inject constructor(
    rutaRepository: RutaRepository,
    private val horarioRepository: HorarioRepository,
) : ListaGestionViewModel<HorarioItem>() {

    val estado: StateFlow<HorariosUiState> = combine(
        rutaRepository.observarRutas(),
        horarioRepository.observarHorarios(),
        aEliminar,
    ) { rutas, horarios, eliminar ->
        val porId = rutas.associateBy { it.id }
        HorariosUiState(
            cargando = false,
            horarios = horarios
                .map { HorarioItem(it, porId[it.rutaId]?.letra ?: "?", porId[it.rutaId]?.nombre.orEmpty()) }
                .sortedBy { it.letraRuta },
            aEliminar = eliminar,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HorariosUiState())

    /** CU Eliminar horario (21): la ruta queda libre para otro horario (D9, se calcula). */
    override suspend fun eliminar(elemento: HorarioItem): Result<Unit> = horarioRepository.eliminar(elemento.horario.id)
}

// ---------- Formulario (CU Agregar horario 19 y Modificar horarios 20) ----------

data class HorarioDatos(
    val rutaId: Long? = null,
    val primerBus: LocalTime? = null,
    val ultimoBus: LocalTime? = null,
    val frecuencia: String = "",
)

enum class CampoHorario { RUTA, PRIMER_BUS, ULTIMO_BUS, FRECUENCIA }

sealed interface HorarioEvento {
    data class Ruta(val id: Long) : HorarioEvento
    data class PrimerBus(val hora: LocalTime) : HorarioEvento
    data class UltimoBus(val hora: LocalTime) : HorarioEvento
    data class Frecuencia(val valor: String) : HorarioEvento
}

@HiltViewModel(assistedFactory = HorarioFormViewModel.Factory::class)
class HorarioFormViewModel @AssistedInject constructor(
    @Assisted private val id: Long?,
    rutaRepository: RutaRepository,
    private val horarioRepository: HorarioRepository,
) : FormularioViewModel<HorarioDatos, CampoHorario>(id, HorarioDatos()) {

    /** Rutas sin horario, más la del horario que se edita (D9: un horario por ruta). */
    val rutasDisponibles: StateFlow<List<Ruta>> = combine(
        rutaRepository.observarRutas(),
        horarioRepository.observarHorarios(),
    ) { rutas, horarios ->
        val ocupadas = horarios.filter { it.id != id }.map { it.rutaId }.toSet()
        rutas.filter { it.id !in ocupadas }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        iniciar()
    }

    fun onEvento(evento: HorarioEvento) {
        when (evento) {
            is HorarioEvento.Ruta -> editar(CampoHorario.RUTA) { it.copy(rutaId = evento.id) }
            is HorarioEvento.PrimerBus -> editar(CampoHorario.PRIMER_BUS, CampoHorario.ULTIMO_BUS) {
                it.copy(primerBus = evento.hora)
            }
            is HorarioEvento.UltimoBus -> editar(CampoHorario.ULTIMO_BUS) { it.copy(ultimoBus = evento.hora) }
            is HorarioEvento.Frecuencia -> editar(CampoHorario.FRECUENCIA) {
                it.copy(frecuencia = evento.valor.filter(Char::isDigit).take(3))
            }
        }
    }

    override suspend fun cargar(id: Long): HorarioDatos? =
        horarioRepository.observarHorarios().first().firstOrNull { it.id == id }?.let {
            HorarioDatos(it.rutaId, it.horaPrimerBus, it.horaUltimoBus, it.frecuenciaMinutos.toString())
        }

    override fun validar(datos: HorarioDatos): Map<CampoHorario, UiText> = buildMap {
        if (datos.rutaId == null) put(CampoHorario.RUTA, Errores.seleccion)
        if (datos.primerBus == null) put(CampoHorario.PRIMER_BUS, Errores.obligatorio)
        when {
            datos.ultimoBus == null -> put(CampoHorario.ULTIMO_BUS, Errores.obligatorio)
            datos.ultimoBus == datos.primerBus -> put(CampoHorario.ULTIMO_BUS, UiText.de(R.string.error_horas_iguales))
        }
        Errores.entero(datos.frecuencia, Validaciones.RANGO_FRECUENCIA_MINUTOS)?.let { put(CampoHorario.FRECUENCIA, it) }
    }

    override suspend fun persistir(id: Long?, datos: HorarioDatos): Result<Long> = horarioRepository.guardar(
        Horario(
            id = id ?: 0,
            rutaId = checkNotNull(datos.rutaId),
            horaPrimerBus = checkNotNull(datos.primerBus),
            horaUltimoBus = checkNotNull(datos.ultimoBus),
            frecuenciaMinutos = datos.frecuencia.toInt(),
        ),
    )

    override fun campoDeError(error: Throwable): CampoHorario? =
        if ((error as? ErrorDominio.Duplicado)?.campo == ErrorDominio.Campo.HORARIO_RUTA) CampoHorario.RUTA else null

    @AssistedFactory
    interface Factory {
        fun create(id: Long?): HorarioFormViewModel
    }
}
