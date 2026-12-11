package com.nuevacalifornia.rutas.feature.auth

import app.cash.turbine.test
import com.nuevacalifornia.rutas.R
import com.nuevacalifornia.rutas.core.ui.UiText
import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.domain.model.SolicitudRecuperacion
import com.nuevacalifornia.rutas.feature.auth.login.LoginEvento
import com.nuevacalifornia.rutas.feature.auth.login.LoginViewModel
import com.nuevacalifornia.rutas.feature.auth.recuperar.PasoRecuperacion
import com.nuevacalifornia.rutas.feature.auth.recuperar.RecuperarEfecto
import com.nuevacalifornia.rutas.feature.auth.recuperar.RecuperarEvento
import com.nuevacalifornia.rutas.feature.auth.recuperar.RecuperarViewModel
import com.nuevacalifornia.rutas.feature.auth.registro.RegistroEfecto
import com.nuevacalifornia.rutas.feature.auth.registro.RegistroEvento
import com.nuevacalifornia.rutas.feature.auth.registro.RegistroViewModel
import com.nuevacalifornia.rutas.testutil.FakeAuthRepository
import com.nuevacalifornia.rutas.testutil.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val auth = FakeAuthRepository()

    @Test
    fun `precarga el correo recibido en la navegacion`() {
        val vm = LoginViewModel("maria@demo.pe", auth)
        assertEquals("maria@demo.pe", vm.estado.value.correo)
    }

    @Test
    fun `no llama al repositorio si los campos son invalidos`() {
        val vm = LoginViewModel(null, auth)
        vm.onEvento(LoginEvento.CorreoCambiado("no-es-correo"))
        vm.onEvento(LoginEvento.Entrar)

        val estado = vm.estado.value
        assertEquals(UiText.de(R.string.error_correo_invalido), estado.errorCorreo)
        assertEquals(UiText.de(R.string.error_campo_obligatorio), estado.errorContrasena)
        assertTrue(auth.llamadasLogin.isEmpty())
    }

    @Test
    fun `login exitoso limpia la contrasena`() {
        val vm = LoginViewModel(null, auth)
        vm.onEvento(LoginEvento.CorreoCambiado("maria@demo.pe"))
        vm.onEvento(LoginEvento.ContrasenaCambiada("Rutas2026"))
        vm.onEvento(LoginEvento.Entrar)

        assertEquals(listOf("maria@demo.pe" to "Rutas2026"), auth.llamadasLogin)
        assertEquals("", vm.estado.value.contrasena)
        assertFalse(vm.estado.value.cargando)
        assertNull(vm.estado.value.error)
    }

    @Test
    fun `credenciales invalidas muestran un mensaje generico`() {
        auth.resultadoLogin = Result.failure(ErrorDominio.CredencialesInvalidas())
        val vm = LoginViewModel("maria@demo.pe", auth)
        vm.onEvento(LoginEvento.ContrasenaCambiada("mala"))
        vm.onEvento(LoginEvento.Entrar)

        assertEquals(UiText.de(R.string.error_credenciales), vm.estado.value.error)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun `editar un campo borra el error`() {
        auth.resultadoLogin = Result.failure(ErrorDominio.DemasiadosIntentos(30))
        val vm = LoginViewModel("maria@demo.pe", auth)
        vm.onEvento(LoginEvento.ContrasenaCambiada("x"))
        vm.onEvento(LoginEvento.Entrar)
        assertEquals(UiText.de(R.string.error_demasiados_intentos, 30L), vm.estado.value.error)

        vm.onEvento(LoginEvento.ContrasenaCambiada("y"))
        assertNull(vm.estado.value.error)
    }
}

class RegistroViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val auth = FakeAuthRepository()

    private fun RegistroViewModel.llenar(correo: String = "maria@demo.pe", confirmacion: String = "Rutas2026") {
        onEvento(RegistroEvento.NombreCambiado("María"))
        onEvento(RegistroEvento.ApellidoCambiado("López"))
        onEvento(RegistroEvento.CorreoCambiado(correo))
        onEvento(RegistroEvento.CelularCambiado("912 345 678"))
        onEvento(RegistroEvento.ContrasenaCambiada("Rutas2026"))
        onEvento(RegistroEvento.ConfirmacionCambiada(confirmacion))
    }

    @Test
    fun `el celular solo acepta digitos`() {
        val vm = RegistroViewModel(auth)
        vm.onEvento(RegistroEvento.CelularCambiado("9a1-2 3456789"))
        assertEquals("912345678", vm.estado.value.celular)
    }

    @Test
    fun `contrasenas distintas no se envian`() {
        val vm = RegistroViewModel(auth)
        vm.llenar(confirmacion = "Otra2026")
        vm.onEvento(RegistroEvento.Registrar)

        assertEquals(UiText.de(R.string.error_contrasenas_distintas), vm.estado.value.errorConfirmacion)
        assertTrue(auth.registros.isEmpty())
    }

    @Test
    fun `registro exitoso emite el correo normalizado`() = runTest {
        val vm = RegistroViewModel(auth)
        vm.efectos.test {
            vm.llenar(correo = "Maria@Demo.pe")
            vm.onEvento(RegistroEvento.Registrar)

            assertEquals(RegistroEfecto.Registrado("maria@demo.pe"), awaitItem())
        }
        assertEquals("912345678", auth.registros.single().celular)
        assertEquals("", vm.estado.value.contrasena)
    }

    @Test
    fun `correo ya registrado se marca en su campo`() {
        auth.resultadoRegistro = Result.failure(ErrorDominio.CorreoYaRegistrado())
        val vm = RegistroViewModel(auth)
        vm.llenar()
        vm.onEvento(RegistroEvento.Registrar)

        assertEquals(UiText.de(R.string.error_correo_registrado), vm.estado.value.errorCorreo)
        assertNull(vm.estado.value.error)
    }
}

class RecuperarViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val auth = FakeAuthRepository()

    @Test
    fun `flujo completo en tres pasos`() = runTest {
        val vm = RecuperarViewModel(auth)
        vm.efectos.test {
            vm.onEvento(RecuperarEvento.CorreoCambiado("maria@demo.pe"))
            vm.onEvento(RecuperarEvento.EnviarCodigo)
            assertEquals(PasoRecuperacion.CODIGO, vm.estado.value.paso)
            assertEquals("123456", vm.estado.value.codigoDepuracion) // los tests corren en debug

            vm.onEvento(RecuperarEvento.CodigoCambiado("123456"))
            vm.onEvento(RecuperarEvento.ValidarCodigo)
            assertEquals(PasoRecuperacion.CONTRASENA, vm.estado.value.paso)

            vm.onEvento(RecuperarEvento.ContrasenaCambiada("Nueva2026"))
            vm.onEvento(RecuperarEvento.ConfirmacionCambiada("Nueva2026"))
            vm.onEvento(RecuperarEvento.Guardar)

            assertEquals(RecuperarEfecto.Restablecida("maria@demo.pe"), awaitItem())
        }
    }

    @Test
    fun `codigo incorrecto se queda en el paso del codigo`() {
        auth.resultadoValidacion = Result.failure(ErrorDominio.CodigoInvalido())
        val vm = RecuperarViewModel(auth)
        vm.onEvento(RecuperarEvento.CorreoCambiado("maria@demo.pe"))
        vm.onEvento(RecuperarEvento.EnviarCodigo)
        vm.onEvento(RecuperarEvento.CodigoCambiado("000000"))
        vm.onEvento(RecuperarEvento.ValidarCodigo)

        assertEquals(PasoRecuperacion.CODIGO, vm.estado.value.paso)
        assertEquals(UiText.de(R.string.error_codigo_invalido), vm.estado.value.error)
    }

    @Test
    fun `codigo expirado al guardar vuelve al primer paso`() {
        auth.resultadoRestablecer = Result.failure(ErrorDominio.CodigoExpirado())
        val vm = RecuperarViewModel(auth)
        vm.onEvento(RecuperarEvento.CorreoCambiado("maria@demo.pe"))
        vm.onEvento(RecuperarEvento.EnviarCodigo)
        vm.onEvento(RecuperarEvento.CodigoCambiado("123456"))
        vm.onEvento(RecuperarEvento.ValidarCodigo)
        vm.onEvento(RecuperarEvento.ContrasenaCambiada("Nueva2026"))
        vm.onEvento(RecuperarEvento.ConfirmacionCambiada("Nueva2026"))
        vm.onEvento(RecuperarEvento.Guardar)

        assertEquals(PasoRecuperacion.CORREO, vm.estado.value.paso)
        assertEquals(UiText.de(R.string.error_codigo_expirado), vm.estado.value.error)
        assertNull(vm.estado.value.codigoDepuracion)
    }

    @Test
    fun `atras retrocede un paso y en el primero sale`() = runTest {
        auth.resultadoSolicitud = Result.success(SolicitudRecuperacion(null))
        val vm = RecuperarViewModel(auth)
        vm.onEvento(RecuperarEvento.CorreoCambiado("maria@demo.pe"))
        vm.onEvento(RecuperarEvento.EnviarCodigo)
        assertEquals(PasoRecuperacion.CODIGO, vm.estado.value.paso)

        vm.efectos.test {
            vm.onEvento(RecuperarEvento.PasoAnterior)
            assertEquals(PasoRecuperacion.CORREO, vm.estado.value.paso)
            vm.onEvento(RecuperarEvento.PasoAnterior)
            assertEquals(RecuperarEfecto.Salir, awaitItem())
        }
    }
}
