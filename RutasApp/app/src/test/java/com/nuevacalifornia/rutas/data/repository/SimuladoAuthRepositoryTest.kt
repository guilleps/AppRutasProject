package com.nuevacalifornia.rutas.data.repository

import com.nuevacalifornia.rutas.data.seguridad.HasherContrasena
import com.nuevacalifornia.rutas.data.seguridad.LimitadorIntentos
import com.nuevacalifornia.rutas.domain.error.ErrorDominio
import com.nuevacalifornia.rutas.domain.model.EstadoSesion
import com.nuevacalifornia.rutas.domain.model.NuevoUsuario
import com.nuevacalifornia.rutas.domain.model.Rol
import com.nuevacalifornia.rutas.testutil.FakeAlmacenSesion
import com.nuevacalifornia.rutas.testutil.FakeCargaInicial
import com.nuevacalifornia.rutas.testutil.FakeUsuarioDao
import com.nuevacalifornia.rutas.testutil.RelojControlado
import java.time.Duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SimuladoAuthRepositoryTest {

    private val dao = FakeUsuarioDao()
    private val almacen = FakeAlmacenSesion()
    private val carga = FakeCargaInicial()
    private val reloj = RelojControlado()

    private fun TestScope.repositorio() = SimuladoAuthRepository(
        usuarioDao = dao,
        hasher = HasherContrasena(),
        almacenSesion = almacen,
        cargaInicial = carga,
        limitador = LimitadorIntentos(reloj),
        reloj = reloj,
        cpu = UnconfinedTestDispatcher(testScheduler),
    )

    private val nuevo = NuevoUsuario("María", "López", " Maria@Demo.pe ", "912345678", "Rutas2026")

    private inline fun <reified E : Throwable> Result<*>.fallaCon() {
        val error = exceptionOrNull()
        assertTrue("Se esperaba ${E::class.simpleName} y fue $error", error is E)
    }

    @Test
    fun `registrar crea un pasajero con correo normalizado y no inicia sesion`() = runTest {
        val usuario = repositorio().registrar(nuevo).getOrThrow()

        assertEquals("maria@demo.pe", usuario.correo)
        assertEquals(Rol.PASAJERO, usuario.rol)
        assertEquals(EstadoSesion.NoAutenticado, almacen.estadoActual)
        val guardado = dao.buscarPorCorreo("maria@demo.pe")!!
        assertTrue(guardado.hashContrasena.startsWith("pbkdf2_sha256$"))
        assertTrue(carga.llamadas > 0)
    }

    @Test
    fun `registrar rechaza correo o celular repetidos`() = runTest {
        val repo = repositorio()
        repo.registrar(nuevo).getOrThrow()

        repo.registrar(nuevo.copy(correo = "MARIA@demo.pe", celular = "987654321")).fallaCon<ErrorDominio.CorreoYaRegistrado>()
        repo.registrar(nuevo.copy(correo = "otra@demo.pe")).fallaCon<ErrorDominio.CelularYaRegistrado>()
    }

    @Test
    fun `registrar valida los datos aunque la UI ya lo haga`() = runTest {
        repositorio().registrar(nuevo.copy(contrasena = "123")).fallaCon<IllegalArgumentException>()
    }

    @Test
    fun `login correcto guarda la sesion con un token aleatorio`() = runTest {
        val repo = repositorio()
        repo.registrar(nuevo).getOrThrow()

        val usuario = repo.iniciarSesion("MARIA@demo.pe", "Rutas2026").getOrThrow()

        assertEquals(EstadoSesion.Autenticado(usuario.id, Rol.PASAJERO), almacen.estadoActual)
        assertEquals(1, almacen.tokens.size)
        assertTrue("Token de 256 bits", almacen.tokens.single().length >= 43)
    }

    @Test
    fun `login con contrasena incorrecta o correo inexistente da el mismo error`() = runTest {
        val repo = repositorio()
        repo.registrar(nuevo).getOrThrow()

        repo.iniciarSesion("maria@demo.pe", "Otra2026").fallaCon<ErrorDominio.CredencialesInvalidas>()
        repo.iniciarSesion("nadie@demo.pe", "Rutas2026").fallaCon<ErrorDominio.CredencialesInvalidas>()
        assertEquals(EstadoSesion.NoAutenticado, almacen.estadoActual)
    }

    @Test
    fun `tras 5 fallos se bloquea incluso con la contrasena correcta`() = runTest {
        val repo = repositorio()
        repo.registrar(nuevo).getOrThrow()
        repeat(LimitadorIntentos.MAX_FALLOS) { repo.iniciarSesion("maria@demo.pe", "mala") }

        repo.iniciarSesion("maria@demo.pe", "Rutas2026").fallaCon<ErrorDominio.DemasiadosIntentos>()

        reloj.avanzar(LimitadorIntentos.BLOQUEO)
        assertTrue(repo.iniciarSesion("maria@demo.pe", "Rutas2026").isSuccess)
    }

    @Test
    fun `recuperacion completa cambia la contrasena`() = runTest {
        val repo = repositorio()
        repo.registrar(nuevo).getOrThrow()

        val codigo = repo.solicitarRecuperacion("maria@demo.pe").getOrThrow().codigoDepuracion
        assertNotNull(codigo)
        repo.validarCodigo("maria@demo.pe", codigo!!).getOrThrow()
        repo.restablecerContrasena("maria@demo.pe", codigo, "Nueva2026").getOrThrow()

        repo.iniciarSesion("maria@demo.pe", "Rutas2026").fallaCon<ErrorDominio.CredencialesInvalidas>()
        assertTrue(repo.iniciarSesion("maria@demo.pe", "Nueva2026").isSuccess)
        // El código es de un solo uso.
        repo.restablecerContrasena("maria@demo.pe", codigo, "Otra2026").fallaCon<ErrorDominio.CodigoInvalido>()
    }

    @Test
    fun `solicitar recuperacion responde igual exista o no el correo`() = runTest {
        val respuesta = repositorio().solicitarRecuperacion("nadie@demo.pe")
        assertTrue(respuesta.isSuccess)
    }

    @Test
    fun `el codigo expira a los 10 minutos`() = runTest {
        val repo = repositorio()
        repo.registrar(nuevo).getOrThrow()
        val codigo = repo.solicitarRecuperacion("maria@demo.pe").getOrThrow().codigoDepuracion!!

        reloj.avanzar(Duration.ofMinutes(10))

        repo.validarCodigo("maria@demo.pe", codigo).fallaCon<ErrorDominio.CodigoExpirado>()
    }

    @Test
    fun `el codigo se invalida tras 5 intentos fallidos`() = runTest {
        val repo = repositorio()
        repo.registrar(nuevo).getOrThrow()
        val codigo = repo.solicitarRecuperacion("maria@demo.pe").getOrThrow().codigoDepuracion!!
        val incorrecto = if (codigo == "000000") "111111" else "000000"

        repeat(5) { repo.validarCodigo("maria@demo.pe", incorrecto).fallaCon<ErrorDominio.CodigoInvalido>() }

        repo.validarCodigo("maria@demo.pe", codigo).fallaCon<ErrorDominio.CodigoInvalido>()
    }
}
