package com.nuevacalifornia.rutas.feature.admin.tarifas

import androidx.lifecycle.viewModelScope
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.core.ui.formulario.FormularioViewModel
import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.domain.model.Ruta
import com.nuevacalifornia.rutas.domain.model.Tarifa
import com.nuevacalifornia.rutas.domain.model.TipoTarifa
import com.nuevacalifornia.rutas.domain.repository.RutaRepository
import com.nuevacalifornia.rutas.domain.repository.TarifaRepository
import com.nuevacalifornia.rutas.domain.validacion.Montos
import com.nuevacalifornia.rutas.domain.validacion.Validaciones
import com.nuevacalifornia.rutas.feature.admin.comun.Errores
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn

data class TarifaDatos(
    val rutaId: Long? = null,
    val tipo: TipoTarifa? = null,
    val precio: String = "",
    val descripcion: String = "",
    val restriccion: String = "",
)

enum class CampoTarifa { RUTA, TIPO, PRECIO, DESCRIPCION, RESTRICCION }

data class TarifaOpciones(
    val rutas: List<Ruta> = emptyList(),
    /** Tipos que ya tiene la ruta elegida (sin contar la tarifa que se edita). */
    val tiposOcupados: Set<TipoTarifa> = emptySet(),
)

sealed interface TarifaEvento {
    data class Ruta(val id: Long) : TarifaEvento
    data class Tipo(val tipo: TipoTarifa) : TarifaEvento
    data class Precio(val valor: String) : TarifaEvento
    data class Descripcion(val valor: String) : TarifaEvento
    data class Restriccion(val valor: String) : TarifaEvento
}

/** CU Agregar tarifa (28) y Modificar tarifa (29). */
@HiltViewModel(assistedFactory = TarifaFormViewModel.Factory::class)
class TarifaFormViewModel @AssistedInject constructor(
    @Assisted("id") private val id: Long?,
    @Assisted("rutaInicial") rutaInicial: Long?,
    rutaRepository: RutaRepository,
    private val tarifaRepository: TarifaRepository,
) : FormularioViewModel<TarifaDatos, CampoTarifa>(id, TarifaDatos(rutaId = rutaInicial)) {

    val opciones: StateFlow<TarifaOpciones> = combine(
        rutaRepository.observarRutas(),
        tarifaRepository.observarTarifas(),
        estado.map { it.datos.rutaId }.distinctUntilChanged(),
    ) { rutas, tarifas, rutaElegida ->
        TarifaOpciones(
            rutas = rutas,
            tiposOcupados = tarifas.filter { it.rutaId == rutaElegida && it.id != id }.map { it.tipo }.toSet(),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TarifaOpciones())

    init {
        iniciar()
    }

    fun onEvento(evento: TarifaEvento) {
        when (evento) {
            is TarifaEvento.Ruta -> editar(CampoTarifa.RUTA, CampoTarifa.TIPO) { it.copy(rutaId = evento.id) }
            is TarifaEvento.Tipo -> editar(CampoTarifa.TIPO) { it.copy(tipo = evento.tipo) }
            is TarifaEvento.Precio -> editar(CampoTarifa.PRECIO) {
                it.copy(precio = evento.valor.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(6))
            }
            is TarifaEvento.Descripcion -> editar(CampoTarifa.DESCRIPCION) {
                it.copy(descripcion = evento.valor.take(Validaciones.LONGITUD_MAXIMA_DESCRIPCION))
            }
            is TarifaEvento.Restriccion -> editar(CampoTarifa.RESTRICCION) {
                it.copy(restriccion = evento.valor.take(Validaciones.LONGITUD_MAXIMA_DESCRIPCION))
            }
        }
    }

    override suspend fun cargar(id: Long): TarifaDatos? = tarifaRepository.observarTarifa(id).first()?.let {
        TarifaDatos(it.rutaId, it.tipo, Montos.aTexto(it.precioCentimos), it.descripcion, it.restriccion.orEmpty())
    }

    override fun validar(datos: TarifaDatos): Map<CampoTarifa, UiText> = buildMap {
        if (datos.rutaId == null) put(CampoTarifa.RUTA, Errores.seleccion)
        when {
            datos.tipo == null -> put(CampoTarifa.TIPO, Errores.seleccion)
            datos.tipo in opciones.value.tiposOcupados -> put(CampoTarifa.TIPO, UiText.de(R.string.error_duplicado_tarifa))
        }
        Errores.precio(datos.precio)?.let { put(CampoTarifa.PRECIO, it) }
        Errores.texto(datos.descripcion, max = Validaciones.LONGITUD_MAXIMA_DESCRIPCION)?.let {
            put(CampoTarifa.DESCRIPCION, it)
        }
    }

    override suspend fun persistir(id: Long?, datos: TarifaDatos): Result<Long> = tarifaRepository.guardar(
        Tarifa(
            id = id ?: 0,
            rutaId = checkNotNull(datos.rutaId),
            tipo = checkNotNull(datos.tipo),
            precioCentimos = checkNotNull(Montos.aCentimos(datos.precio)),
            descripcion = datos.descripcion.trim(),
            restriccion = datos.restriccion.trim().ifEmpty { null },
        ),
    )

    override fun campoDeError(error: Throwable): CampoTarifa? =
        if (error is ErrorDominio.Duplicado && error.campo == ErrorDominio.Campo.TIPO_TARIFA) CampoTarifa.TIPO else null

    @AssistedFactory
    interface Factory {
        fun create(@Assisted("id") id: Long?, @Assisted("rutaInicial") rutaInicial: Long?): TarifaFormViewModel
    }
}
