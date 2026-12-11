package com.nuevacalifornia.rutas.feature.admin.tarifas

import androidx.lifecycle.viewModelScope
import com.nuevacalifornia.rutas.core.ui.formulario.ListaGestionViewModel
import com.nuevacalifornia.rutas.domain.model.Ruta
import com.nuevacalifornia.rutas.domain.model.Tarifa
import com.nuevacalifornia.rutas.domain.repository.RutaRepository
import com.nuevacalifornia.rutas.domain.repository.TarifaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TarifaItem(val tarifa: Tarifa, val letraRuta: String)

data class TarifasUiState(
    val cargando: Boolean = true,
    val rutas: List<Ruta> = emptyList(),
    val filtroRutaId: Long? = null,
    val tarifas: List<TarifaItem> = emptyList(),
    val aEliminar: TarifaItem? = null,
)

/** CU Gestionar tarifas (27): lista filtrable por ruta (D11) y eliminación con confirmación. */
@HiltViewModel
class TarifasViewModel @Inject constructor(
    rutaRepository: RutaRepository,
    private val tarifaRepository: TarifaRepository,
) : ListaGestionViewModel<TarifaItem>() {

    private val filtro = MutableStateFlow<Long?>(null)

    val estado: StateFlow<TarifasUiState> = combine(
        rutaRepository.observarRutas(),
        tarifaRepository.observarTarifas(),
        filtro,
        aEliminar,
    ) { rutas, tarifas, filtroRuta, eliminar ->
        val letras = rutas.associate { it.id to it.letra }
        TarifasUiState(
            cargando = false,
            rutas = rutas,
            filtroRutaId = filtroRuta,
            tarifas = tarifas
                .filter { filtroRuta == null || it.rutaId == filtroRuta }
                .map { TarifaItem(it, letras[it.rutaId] ?: "?") }
                .sortedWith(compareBy<TarifaItem> { it.letraRuta }.thenByDescending { it.tarifa.precioCentimos }),
            aEliminar = eliminar,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TarifasUiState())

    fun filtrar(rutaId: Long?) {
        filtro.value = rutaId
    }

    override suspend fun eliminar(elemento: TarifaItem): Result<Unit> = tarifaRepository.eliminar(elemento.tarifa.id)
}
