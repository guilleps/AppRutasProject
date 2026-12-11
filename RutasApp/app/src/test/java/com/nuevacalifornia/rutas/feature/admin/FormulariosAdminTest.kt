package com.nuevacalifornia.rutas.feature.admin

import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.core.ui.formulario.FormularioEfecto
import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.domain.model.Coordenada
import com.nuevacalifornia.rutas.domain.model.Sentido
import com.nuevacalifornia.rutas.domain.model.TipoTarifa
import com.nuevacalifornia.rutas.domain.model.Unidad
import com.nuevacalifornia.rutas.feature.admin.choferes.CampoChofer
import com.nuevacalifornia.rutas.feature.admin.choferes.ChoferEvento
import com.nuevacalifornia.rutas.feature.admin.choferes.ChoferFormViewModel
import com.nuevacalifornia.rutas.feature.admin.horarios.CampoHorario
import com.nuevacalifornia.rutas.feature.admin.horarios.HorarioEvento
import com.nuevacalifornia.rutas.feature.admin.horarios.HorarioFormViewModel
import com.nuevacalifornia.rutas.feature.admin.rutas.CampoRuta
import com.nuevacalifornia.rutas.feature.admin.rutas.RutaEvento
import com.nuevacalifornia.rutas.feature.admin.rutas.RutaFormViewModel
import com.nuevacalifornia.rutas.feature.admin.tarifas.CampoTarifa
import com.nuevacalifornia.rutas.feature.admin.tarifas.TarifaDatos
import com.nuevacalifornia.rutas.feature.admin.tarifas.TarifaEvento
import com.nuevacalifornia.rutas.feature.admin.tarifas.TarifaFormViewModel
import com.nuevacalifornia.rutas.feature.admin.unidades.CampoUnidad
import com.nuevacalifornia.rutas.feature.admin.unidades.UnidadEvento
import com.nuevacalifornia.rutas.feature.admin.unidades.UnidadFormViewModel
import com.nuevacalifornia.rutas.testutil.FakeChoferRepository
import com.nuevacalifornia.rutas.testutil.FakeHorarioRepository
import com.nuevacalifornia.rutas.testutil.FakeRutaRepository
import com.nuevacalifornia.rutas.testutil.FakeTarifaRepository
import com.nuevacalifornia.rutas.testutil.FakeUnidadRepository
import com.nuevacalifornia.rutas.testutil.MainDispatcherRule
import com.nuevacalifornia.rutas.testutil.horario
import com.nuevacalifornia.rutas.testutil.tarifa
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private val REVISAR = UiText.de(R.string.form_revisar_campos)
private val SELECCION = UiText.de(R.string.error_seleccion_obligatoria)
private val GUARDADO = FormularioEfecto.Guardado(UiText.de(R.string.form_guardado_exitoso))
private val MODIFICADO = FormularioEfecto.Guardado(UiText.de(R.string.form_modificacion_exitosa))

class TarifaFormViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val rutas = FakeRutaRepository()
    private val tarifas = FakeTarifaRepository(listOf(tarifa(1, rutaId = 1, TipoTarifa.GENERAL, 150)))

    private fun crear(id: Long? = null, rutaInicial: Long? = null) = TarifaFormViewModel(id, rutaInicial, rutas, tarifas)

    private fun TarifaFormViewModel.completar(tipo: TipoTarifa, precio: String = "1.50") {
        onEvento(TarifaEvento.Tipo(tipo))
        onEvento(TarifaEvento.Precio(precio))
        onEvento(TarifaEvento.Descripcion("Pasaje adulto"))
    }

    @Test
    fun `no guarda si faltan campos obligatorios`() {
        val vm = crear()
        vm.guardar()

        val estado = vm.estado.value
        assertEquals(setOf(CampoTarifa.RUTA, CampoTarifa.TIPO, CampoTarifa.PRECIO, CampoTarifa.DESCRIPCION), estado.errores.keys)
        assertEquals(REVISAR, estado.error)
        assertTrue(tarifas.guardados.isEmpty())
    }

    @Test
    fun `un tipo de tarifa no se repite en la misma ruta pero si en otra`() = runTest {
        val vm = crear(rutaInicial = 1)
        assertEquals(setOf(TipoTarifa.GENERAL), vm.opciones.value.tiposOcupados)

        vm.completar(TipoTarifa.GENERAL)
        vm.guardar()
        assertEquals(UiText.de(R.string.error_duplicado_tarifa), vm.estado.value.errorDe(CampoTarifa.TIPO))
        assertTrue(tarifas.guardados.isEmpty())

        // Cambiar de ruta borra el error del tipo: en la ruta B el tipo general está libre.
        vm.onEvento(TarifaEvento.Ruta(2))
        assertNull(vm.estado.value.errorDe(CampoTarifa.TIPO))
        assertTrue(vm.opciones.value.tiposOcupados.isEmpty())
        vm.guardar()

        assertEquals(GUARDADO, vm.efectos.first())
        val guardada = tarifas.guardados.single()
        assertEquals(2L, guardada.rutaId)
        assertEquals(150, guardada.precioCentimos)
        assertNull(guardada.restriccion)
    }

    @Test
    fun `el precio se valida y se guarda en centimos`() = runTest {
        val vm = crear(rutaInicial = 2)
        vm.completar(TipoTarifa.ESCOLAR, precio = "75")
        vm.guardar()
        assertEquals(
            UiText.de(R.string.error_precio, "50.00"),
            vm.estado.value.errorDe(CampoTarifa.PRECIO),
        )

        vm.onEvento(TarifaEvento.Precio("0,8"))
        vm.guardar()
        assertEquals(GUARDADO, vm.efectos.first())
        assertEquals(80, tarifas.guardados.single().precioCentimos)
    }

    @Test
    fun `vaciar todo deja el formulario como al entrar`() {
        val vm = crear(rutaInicial = 2)
        vm.onEvento(TarifaEvento.Precio("9"))
        vm.guardar()
        assertTrue(vm.estado.value.errores.isNotEmpty())

        vm.reiniciar()
        assertEquals(TarifaDatos(rutaId = 2), vm.estado.value.datos)
        assertTrue(vm.estado.value.errores.isEmpty())
        assertNull(vm.estado.value.error)
    }

    @Test
    fun `al modificar carga los datos, su propio tipo no cuenta como ocupado y restaurar deshace los cambios`() = runTest {
        val vm = crear(id = 1)
        val original = vm.estado.value.datos
        assertFalse(vm.estado.value.cargando)
        assertEquals("1.50", original.precio)
        assertEquals(TipoTarifa.GENERAL, original.tipo)
        assertTrue(vm.opciones.value.tiposOcupados.isEmpty())

        vm.onEvento(TarifaEvento.Precio("2"))
        assertTrue(vm.estado.value.hayCambios)
        vm.reiniciar()
        assertEquals(original, vm.estado.value.datos)

        vm.onEvento(TarifaEvento.Precio("2"))
        vm.guardar()
        assertEquals(MODIFICADO, vm.efectos.first())
        assertEquals(1L, tarifas.guardados.single().id)
        assertEquals(200, tarifas.guardados.single().precioCentimos)
    }

    @Test
    fun `el duplicado detectado por el repositorio se muestra en el campo tipo`() {
        tarifas.fallaGuardar = ErrorDominio.Duplicado(ErrorDominio.Campo.TIPO_TARIFA)
        val vm = crear(rutaInicial = 2)
        vm.completar(TipoTarifa.UNIVERSITARIO)
        vm.guardar()

        assertEquals(UiText.de(R.string.error_duplicado_tarifa), vm.estado.value.errorDe(CampoTarifa.TIPO))
        assertFalse(vm.estado.value.guardando)
    }

    @Test
    fun `si la tarifa ya no existe avisa para cerrar el formulario`() = runTest {
        val vm = crear(id = 99)
        assertEquals(FormularioEfecto.NoEncontrado, vm.efectos.first())
    }
}

class HorarioFormViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val rutas = FakeRutaRepository()
    private val horarios = FakeHorarioRepository(listOf(horario(1, rutaId = 1)))

    @Test
    fun `solo ofrece rutas sin horario, mas la del horario que se edita`() {
        val nuevo = HorarioFormViewModel(null, rutas, horarios)
        assertEquals(listOf(2L, 3L), nuevo.rutasDisponibles.value.map { it.id })

        val edicion = HorarioFormViewModel(1, rutas, horarios)
        assertEquals(listOf(1L, 2L, 3L), edicion.rutasDisponibles.value.map { it.id })
    }

    @Test
    fun `valida horas distintas y frecuencia en rango`() {
        val vm = HorarioFormViewModel(null, rutas, horarios)
        vm.onEvento(HorarioEvento.Ruta(2))
        vm.onEvento(HorarioEvento.PrimerBus(LocalTime.of(6, 0)))
        vm.onEvento(HorarioEvento.UltimoBus(LocalTime.of(6, 0)))
        vm.onEvento(HorarioEvento.Frecuencia("0"))
        vm.guardar()

        val estado = vm.estado.value
        assertEquals(UiText.de(R.string.error_horas_iguales), estado.errorDe(CampoHorario.ULTIMO_BUS))
        assertEquals(UiText.de(R.string.error_rango, 1, 120), estado.errorDe(CampoHorario.FRECUENCIA))

        // Cambiar la primera hora borra también el error de "horas iguales".
        vm.onEvento(HorarioEvento.PrimerBus(LocalTime.of(5, 0)))
        assertNull(vm.estado.value.errorDe(CampoHorario.ULTIMO_BUS))
    }

    @Test
    fun `guarda un horario valido, incluso si cruza la medianoche`() = runTest {
        val vm = HorarioFormViewModel(null, rutas, horarios)
        vm.onEvento(HorarioEvento.Ruta(3))
        vm.onEvento(HorarioEvento.PrimerBus(LocalTime.of(5, 0)))
        vm.onEvento(HorarioEvento.UltimoBus(LocalTime.of(1, 0)))
        vm.onEvento(HorarioEvento.Frecuencia("1a5"))
        assertEquals("15", vm.estado.value.datos.frecuencia)
        vm.guardar()

        assertEquals(GUARDADO, vm.efectos.first())
        val guardado = horarios.guardados.single()
        assertEquals(3L, guardado.rutaId)
        assertEquals(15, guardado.frecuenciaMinutos)
        assertTrue(guardado.enServicio(LocalTime.of(0, 30)))
    }
}

class UnidadFormViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val rutas = FakeRutaRepository()
    private val unidades = FakeUnidadRepository(
        listOf(
            Unidad(1, "001", "T1A-101", 40, rutaId = 1, choferId = 1),
            Unidad(2, "002", "T1A-102", 40, rutaId = 1, choferId = 2),
        ),
    )
    private val choferes = FakeChoferRepository(unidades = unidades)

    private fun crear(id: Long? = null) = UnidadFormViewModel(id, rutas, choferes, unidades)

    @Test
    fun `sin ruta o sin conductor no se puede guardar`() {
        val vm = crear()
        vm.onEvento(UnidadEvento.Numero("011"))
        vm.onEvento(UnidadEvento.Placa("t1a-999"))
        vm.onEvento(UnidadEvento.Capacidad("40"))
        vm.guardar()

        assertEquals("T1A-999", vm.estado.value.datos.placa)
        assertEquals(setOf(CampoUnidad.RUTA, CampoUnidad.CHOFER), vm.estado.value.errores.keys)
        assertEquals(SELECCION, vm.estado.value.errorDe(CampoUnidad.CHOFER))
        assertTrue(unidades.guardados.isEmpty())
    }

    @Test
    fun `un conductor que ya maneja otra unidad no se ofrece`() {
        assertEquals(listOf(3L), crear().opciones.value.choferesDisponibles.map { it.id })
        // Al editar la unidad 1 su propio conductor sigue disponible.
        assertEquals(listOf(1L, 3L), crear(id = 1).opciones.value.choferesDisponibles.map { it.id })
    }

    @Test
    fun `buscar por DNI, elegir y quitar conductor`() = runTest {
        val vm = crear()
        vm.onEvento(UnidadEvento.BuscarChofer("41"))
        assertEquals(listOf(3L), vm.opciones.value.resultadosBusqueda.map { it.id })
        vm.onEvento(UnidadEvento.BuscarChofer("40"))
        assertTrue(vm.opciones.value.resultadosBusqueda.isEmpty()) // 40… ya tienen unidad

        vm.onEvento(UnidadEvento.BuscarChofer("41"))
        vm.onEvento(UnidadEvento.ElegirChofer(3))
        assertEquals(3L, vm.estado.value.datos.choferId)
        assertEquals("", vm.opciones.value.busquedaChofer)

        vm.onEvento(UnidadEvento.QuitarChofer)
        assertNull(vm.estado.value.datos.choferId)

        vm.onEvento(UnidadEvento.ElegirChofer(3))
        vm.onEvento(UnidadEvento.Ruta(2))
        vm.onEvento(UnidadEvento.Numero("011"))
        vm.onEvento(UnidadEvento.Placa("T2B-200"))
        vm.onEvento(UnidadEvento.Capacidad("35"))
        vm.guardar()
        assertEquals(GUARDADO, vm.efectos.first())
        assertEquals(Unidad(0, "011", "T2B-200", 35, rutaId = 2, choferId = 3), unidades.guardados.single())
    }

    @Test
    fun `placa repetida se marca en su campo`() {
        unidades.fallaGuardar = ErrorDominio.Duplicado(ErrorDominio.Campo.PLACA)
        val vm = crear(id = 1)
        vm.onEvento(UnidadEvento.Placa("T1A-102"))
        vm.guardar()

        assertEquals(UiText.de(R.string.error_duplicado_placa), vm.estado.value.errorDe(CampoUnidad.PLACA))
    }
}

class RutaFormViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val rutas = FakeRutaRepository()
    private val p1 = Coordenada(-8.10, -79.00)
    private val p2 = Coordenada(-8.11, -79.01)
    private val p3 = Coordenada(-8.12, -79.02)

    @Test
    fun `los puntos se agregan al sentido elegido y se pueden deshacer`() {
        val vm = RutaFormViewModel(null, rutas)
        vm.onEvento(RutaEvento.AgregarPunto(p1))
        vm.onEvento(RutaEvento.AgregarPunto(p2))
        vm.onEvento(RutaEvento.CambiarSentido(Sentido.VUELTA))
        vm.onEvento(RutaEvento.AgregarPunto(p3))
        assertEquals(listOf(p1, p2), vm.estado.value.datos.ida)
        assertEquals(listOf(p3), vm.estado.value.datos.vuelta)

        vm.onEvento(RutaEvento.DeshacerPunto)
        assertTrue(vm.estado.value.datos.vuelta.isEmpty())

        vm.onEvento(RutaEvento.VueltaIgualIdaInvertida)
        assertEquals(listOf(p2, p1), vm.estado.value.datos.vuelta)

        vm.onEvento(RutaEvento.CambiarSentido(Sentido.IDA))
        vm.onEvento(RutaEvento.VaciarPuntos)
        assertTrue(vm.estado.value.datos.ida.isEmpty())
        assertEquals(listOf(p2, p1), vm.estado.value.datos.vuelta)
    }

    @Test
    fun `exige letra, nombre, color y dos puntos por sentido`() = runTest {
        val vm = RutaFormViewModel(null, rutas)
        vm.onEvento(RutaEvento.Letra("e1"))
        vm.onEvento(RutaEvento.Nombre("Centro - Huanchaco"))
        vm.onEvento(RutaEvento.AgregarPunto(p1))
        vm.guardar()

        val minimo = UiText.de(R.string.error_puntos_insuficientes, 2)
        assertEquals("E", vm.estado.value.datos.letra)
        assertEquals(setOf(CampoRuta.COLOR, CampoRuta.IDA, CampoRuta.VUELTA), vm.estado.value.errores.keys)
        assertEquals(minimo, vm.estado.value.errorDe(CampoRuta.IDA))

        vm.onEvento(RutaEvento.Color("#00838f"))
        vm.onEvento(RutaEvento.AgregarPunto(p2))
        vm.onEvento(RutaEvento.VueltaIgualIdaInvertida)
        vm.guardar()

        assertEquals(GUARDADO, vm.efectos.first())
        val guardada = rutas.guardados.single()
        assertEquals("#00838F", guardada.colorHex)
        assertEquals(listOf(p1, p2), guardada.recorridoIda)
        assertEquals(listOf(p2, p1), guardada.recorridoVuelta)
    }

    @Test
    fun `letra repetida se marca en su campo`() {
        rutas.fallaGuardar = ErrorDominio.Duplicado(ErrorDominio.Campo.LETRA_RUTA)
        val vm = RutaFormViewModel(1, rutas)
        vm.onEvento(RutaEvento.Letra("B"))
        vm.guardar()

        assertEquals(UiText.de(R.string.error_duplicado_letra), vm.estado.value.errorDe(CampoRuta.LETRA))
    }
}

class ChoferFormViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val choferes = FakeChoferRepository()

    @Test
    fun `filtra lo que se escribe en DNI y licencia`() {
        val vm = ChoferFormViewModel(null, choferes)
        vm.onEvento(ChoferEvento.Dni("12ab3456789"))
        vm.onEvento(ChoferEvento.Licencia("q-12345678x"))

        assertEquals("12345678", vm.estado.value.datos.dni)
        assertEquals("Q12345678", vm.estado.value.datos.licencia)
    }

    @Test
    fun `guarda un chofer valido y un DNI repetido se marca en su campo`() = runTest {
        val vm = ChoferFormViewModel(null, choferes)
        vm.onEvento(ChoferEvento.Nombre(" Rosa "))
        vm.onEvento(ChoferEvento.Apellido("Díaz"))
        vm.onEvento(ChoferEvento.Dni("40000001"))
        vm.onEvento(ChoferEvento.Licencia("Q40000001"))
        vm.onEvento(ChoferEvento.Categoria("A-IIIa"))

        choferes.fallaGuardar = ErrorDominio.Duplicado(ErrorDominio.Campo.DNI)
        vm.guardar()
        assertEquals(UiText.de(R.string.error_duplicado_dni), vm.estado.value.errorDe(CampoChofer.DNI))

        choferes.fallaGuardar = null
        vm.onEvento(ChoferEvento.Dni("45000009"))
        assertNull(vm.estado.value.errorDe(CampoChofer.DNI))
        vm.guardar()
        assertEquals(GUARDADO, vm.efectos.first())
        assertEquals("Rosa", choferes.guardados.single().nombre)
    }

    @Test
    fun `sin categoria no se guarda`() {
        val vm = ChoferFormViewModel(null, choferes)
        vm.onEvento(ChoferEvento.Nombre("Rosa"))
        vm.onEvento(ChoferEvento.Apellido("Díaz"))
        vm.onEvento(ChoferEvento.Dni("45000009"))
        vm.onEvento(ChoferEvento.Licencia("Q45000009"))
        vm.guardar()

        assertEquals(setOf(CampoChofer.CATEGORIA), vm.estado.value.errores.keys)
        assertTrue(choferes.guardados.isEmpty())
    }
}
