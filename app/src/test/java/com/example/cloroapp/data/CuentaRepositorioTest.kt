package com.example.cloroapp.data

import com.example.cloroapp.data.model.Rol
import com.example.cloroapp.data.model.SesionActual
import com.example.cloroapp.data.model.Usuario
import com.example.cloroapp.data.network.UsuarioDto
import com.example.cloroapp.data.usuarios.CuentaApi
import com.example.cloroapp.data.usuarios.CuentaRepositorio
import com.example.cloroapp.data.usuarios.PerfilRequest
import com.example.cloroapp.data.usuarios.PreguntaDto
import com.example.cloroapp.data.usuarios.RecuperarRequest
import com.example.cloroapp.data.usuarios.RegistroRequest
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

// Registro, recuperación y perfil con la API de usuario-service simulada
class CuentaRepositorioTest {

    private val api = mockk<CuentaApi>()
    private val ana = Usuario("u1", "Ana Pérez", "operario@cloro.cl", "", Rol.OPERARIO, listOf("g1"))

    @Before
    fun setUp() {
        CuentaRepositorio.apiPrueba = api
        SesionActual.usuario = ana
    }

    @After
    fun tearDown() {
        CuentaRepositorio.apiPrueba = null
        SesionActual.usuario = null
    }

    private fun cuerpo(texto: String): ResponseBody = ResponseBody.create(null, texto)

    @Test
    fun registrarDevuelveElUsuarioCreado() = runTest {
        val datos = RegistroRequest("Pedro", "pedro@cloro.cl", "abcd", "¿Pregunta?", "resp")
        val dto = UsuarioDto("u9", "Pedro", "pedro@cloro.cl", "OPERARIO", emptyList())
        coEvery { api.registrar(datos) } returns dto

        assertEquals(dto, CuentaRepositorio.registrar(datos).getOrThrow())
    }

    @Test
    fun correoRepetidoDevuelveElDetalleDelServidor() = runTest {
        coEvery { api.registrar(any()) } throws
            HttpException(Response.error<Any>(409, cuerpo("""{"detail":"El correo ya está registrado"}""")))

        val resultado = CuentaRepositorio.registrar(RegistroRequest("P", "p@cloro.cl", "abcd", "?", "r"))

        assertEquals("El correo ya está registrado", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun buscarPreguntaLimpiaElCorreo() = runTest {
        coEvery { api.pregunta("operario@cloro.cl") } returns PreguntaDto("¿Mascota?")

        assertEquals("¿Mascota?", CuentaRepositorio.buscarPregunta("  operario@cloro.cl ").getOrThrow())
    }

    @Test
    fun recuperarConExitoYConRespuestaIncorrecta() = runTest {
        val datos = RecuperarRequest("operario@cloro.cl", "firulais", "nueva")
        coEvery { api.recuperar(datos) } returns Response.success(Unit)
        assertTrue(CuentaRepositorio.recuperar(datos).isSuccess)

        coEvery { api.recuperar(datos) } returns
            Response.error(401, cuerpo("""{"detail":"La respuesta no es correcta"}"""))
        assertEquals("La respuesta no es correcta", CuentaRepositorio.recuperar(datos).exceptionOrNull()?.message)
    }

    @Test
    fun actualizarPerfilMandaElIdDeLaSesionYActualizaLaSesion() = runTest {
        val datos = PerfilRequest("Ana María", "ana@cloro.cl", "1234", null)
        // El servidor devuelve otros datos de rol/granjas, pero el perfil no los cambia
        coEvery { api.actualizarPerfil("u1", "u1", datos) } returns
            UsuarioDto("u1", "Ana María", "ana@cloro.cl", "OPERARIO", listOf("g1"))

        val actualizado = CuentaRepositorio.actualizarPerfil(datos).getOrThrow()

        coVerify { api.actualizarPerfil("u1", "u1", datos) }
        assertEquals("Ana María", actualizado.nombre)
        assertEquals("ana@cloro.cl", SesionActual.usuario?.correo)
        assertEquals(Rol.OPERARIO, SesionActual.usuario?.rol)
    }

    @Test
    fun perfilSinSesionNoLlamaAlServidor() = runTest {
        SesionActual.usuario = null

        val resultado = CuentaRepositorio.actualizarPerfil(PerfilRequest("A", "a@cloro.cl", "1", null))

        assertEquals("No hay una sesión iniciada", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { api.actualizarPerfil(any(), any(), any()) }
    }

    @Test
    fun sinConexionAvisaQueNoHayServidor() = runTest {
        coEvery { api.pregunta(any()) } throws IOException("timeout")

        val mensaje = CuentaRepositorio.buscarPregunta("a@cloro.cl").exceptionOrNull()?.message

        assertTrue(mensaje!!.startsWith("No hay conexión con usuario-service"))
    }
}
