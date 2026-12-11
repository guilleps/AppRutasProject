package com.nuevacalifornia.rutas.feature.admin

import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.domain.model.Comentario
import com.nuevacalifornia.rutas.domain.model.TipoTarifa
import com.nuevacalifornia.rutas.domain.model.Unidad
import com.nuevacalifornia.rutas.feature.admin.horarios.HorariosViewModel
import com.nuevacalifornia.rutas.feature.admin.rutas.RutasViewModel
import com.nuevacalifornia.rutas.feature.admin.unidades.UnidadesViewModel
import com.nuevacalifornia.rutas.testutil.FakeChoferRepository
import com.nuevacalifornia.rutas.testutil.FakeComentarioRepository
import com.nuevacalifornia.rutas.testutil.FakeHorarioRepository
import com.nuevacalifornia.rutas.testutil.FakeRutaRepository
import com.nuevacalifornia.rutas.testutil.FakeTarifaRepository
import com.nuevacalifornia.rutas.testutil.FakeUnidadRepository
import com.nuevacalifornia.rutas.testutil.MainDispatcherRule
import com.nuevacalifornia.rutas.testutil.horario
import com.nuevacalifornia.rutas.testutil.tarifa
import java.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/** Las listas usan `WhileSubscribed`: el test se suscribe como lo haría la pantalla. */
@OptIn(ExperimentalCoroutinesApi::class)
private fun <T> TestScope.observar(estado: StateFlow<T>): StateFlow<T> {
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { estado.collect {} }
    return estado
}

class HorariosViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val horarios = FakeHorarioRepository(listOf(horario(1, rutaId = 2), horario(2, rutaId = 1)))

    @Test
    fun `lista los horarios ordenados por letra de ruta`() = runTest {
        val estado = observar(HorariosViewModel(FakeRutaRepository(), horarios).estado)
        assertEquals(listOf("A", "B"), estado.value.horarios.map { it.letraRuta })
    }

    @Test
    fun `eliminar pide confirmacion, se puede cancelar y al confirmar avisa`() = runTest {
        val vm = HorariosViewModel(FakeRutaRepository(), horarios)
        val estado = observar(vm.estado)
        val item = estado.value.horarios.first()

        vm.pedirEliminar(item)
        assertEquals(item, estado.value.aEliminar)
        vm.cancelarEliminar()
        assertNull(estado.value.aEliminar)
        assertEquals(emptyList<Long>(), horarios.eliminados)

        vm.pedirEliminar(item)
        vm.confirmarEliminar()
        assertEquals(UiText.de(R.string.form_eliminacion_exitosa), vm.mensajes.first())
        assertEquals(listOf(item.horario.id), horarios.eliminados)
        assertEquals(1, estado.value.horarios.size)
        assertNull(estado.value.aEliminar)
    }

    @Test
    fun `si el horario ya no existe muestra el error`() = runTest {
        val vm = HorariosViewModel(FakeRutaRepository(), horarios)
        val item = observar(vm.estado).value.horarios.first()
        // Simula que el registro se borró antes de confirmar.
        vm.pedirEliminar(item.copy(horario = item.horario.copy(id = 99)))
        vm.confirmarEliminar()

        assertEquals(UiText.de(R.string.error_no_encontrado), vm.mensajes.first())
    }
}

class RutasViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    @Test
    fun `cada ruta informa lo que se borra o libera al eliminarla`() = runTest {
        val vm = RutasViewModel(
            rutaRepository = FakeRutaRepository(),
            horarioRepository = FakeHorarioRepository(listOf(horario(1, rutaId = 1))),
            tarifaRepository = FakeTarifaRepository(
                listOf(tarifa(1, 1, TipoTarifa.GENERAL), tarifa(2, 1, TipoTarifa.ESCOLAR), tarifa(3, 2, TipoTarifa.GENERAL)),
            ),
            unidadRepository = FakeUnidadRepository(
                listOf(Unidad(1, "001", "T1A-101", 40, 1, null), Unidad(2, "002", "T1A-102", 40, null, null)),
            ),
            comentarioRepository = FakeComentarioRepository(
                listOf(Comentario(1, 1, null, "María", "Buen servicio", Instant.EPOCH)),
            ),
        )
        val porLetra = observar(vm.estado).value.rutas.associateBy { it.ruta.letra }

        with(porLetra.getValue("A")) {
            assertEquals(true, tieneHorario)
            assertEquals(2, tarifas)
            assertEquals(1, unidades)
            assertEquals(1, comentarios)
        }
        with(porLetra.getValue("B")) {
            assertEquals(false, tieneHorario)
            assertEquals(1, tarifas)
            assertEquals(0, unidades)
            assertEquals(0, comentarios)
        }
    }
}

class UnidadesViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    @Test
    fun `busca por numero y muestra ruta y conductor`() = runTest {
        val unidades = FakeUnidadRepository(
            listOf(Unidad(1, "001", "T1A-101", 40, 1, 1), Unidad(2, "012", "T1A-102", 40, null, null)),
        )
        val vm = UnidadesViewModel(unidades, FakeRutaRepository(), FakeChoferRepository())
        val estado = observar(vm.estado)
        assertEquals(2, estado.value.unidades.size)

        vm.buscar("01a")
        assertEquals("01", estado.value.busqueda)
        assertEquals(listOf("012"), estado.value.unidades.map { it.unidad.numero })
        assertNull(estado.value.unidades.single().letraRuta)

        vm.buscar("")
        val primera = estado.value.unidades.first { it.unidad.id == 1L }
        assertEquals("A", primera.letraRuta)
        assertEquals("Juan Pérez", primera.nombreChofer)
    }
}
