package com.nuevacalifornia.rutas.feature.admin.choferes

import androidx.lifecycle.viewModelScope
import com.nuevacalifornia.rutas.core.ui.formulario.ListaGestionViewModel
import com.nuevacalifornia.rutas.domain.model.Chofer
import com.nuevacalifornia.rutas.domain.repository.ChoferRepository
import com.nuevacalifornia.rutas.domain.repository.UnidadRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

/** Conductor con el número de la unidad que maneja (D10), si tiene una. */
data class ChoferItem(val chofer: Chofer, val numeroUnidad: String?)

data class ChoferesUiState(
    val cargando: Boolean = true,
    val busqueda: String = "",
    val choferes: List<ChoferItem> = emptyList(),
    val aEliminar: ChoferItem? = null,
)

/** CU Gestionar choferes (31) y Visualizar choferes (35): búsqueda por DNI o lista completa. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChoferesViewModel @Inject constructor(
    private val choferRepository: ChoferRepository,
    unidadRepository: UnidadRepository,
) : ListaGestionViewModel<ChoferItem>() {

    private val busqueda = MutableStateFlow("")

    val estado: StateFlow<ChoferesUiState> = combine(
        busqueda.flatMapLatest { choferRepository.observarChoferes(it.ifBlank { null }) },
        unidadRepository.observarUnidades(),
        busqueda,
        aEliminar,
    ) { choferes, unidades, texto, eliminar ->
        val unidadPorChofer = unidades.filter { it.choferId != null }.associate { it.choferId to it.numero }
        ChoferesUiState(
            cargando = false,
            busqueda = texto,
            choferes = choferes.map { ChoferItem(it, unidadPorChofer[it.id]) },
            aEliminar = eliminar,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChoferesUiState())

    fun buscar(dni: String) {
        busqueda.value = dni.filter(Char::isDigit).take(8)
    }

    /** CU Eliminar choferes (34): la unidad que manejaba queda sin conductor (FK SET NULL). */
    override suspend fun eliminar(elemento: ChoferItem): Result<Unit> = choferRepository.eliminar(elemento.chofer.id)
}
