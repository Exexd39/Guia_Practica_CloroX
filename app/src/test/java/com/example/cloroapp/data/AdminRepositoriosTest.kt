package com.example.cloroapp.data

import com.example.cloroapp.data.model.Rol
import com.example.cloroapp.data.model.SesionActual
import com.example.cloroapp.data.model.Usuario
import com.example.cloroapp.data.network.UsuarioDto
import com.example.cloroapp.data.puntos.PuntoDto
import com.example.cloroapp.data.puntos.PuntoRequest
import com.example.cloroapp.data.puntos.PuntosAdminApi
import com.example.cloroapp.data.puntos.PuntosAdminRepositorio
import com.example.cloroapp.data.usuarios.UsuarioRequest
import com.example.cloroapp.data.usuarios.UsuariosAdminApi
import com.example.cloroapp.data.usuarios.UsuariosAdminRepositorio
import com.example.cloroapp.data.usuarios.mensajeUsuario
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

// Pruebas de los repositorios de administracion (usuarios y puntos) con la API simulada
class AdminRepositoriosTest {

    private val apiUsuarios = mockk<UsuariosAdminApi>()
    private val apiPuntos = mockk<PuntosAdminApi>()
    private val usuarioDto = mockk<UsuarioDto>(relaxed = true)
    private val punto = PuntoDto("p13", "g1", "N-TQ-99", "Tanque", "TANQUE", null)
    private val datosPunto = PuntoRequest("g1", "N-TQ-99", "Tanque", "TANQUE", null)
    private val datosUsuario = UsuarioRequest("Ana", "ana@cloro.cl", null, "OPERARIO", emptyList())

    @Before
    fun setUp() {
        UsuariosAdminRepositorio.apiPrueba = apiUsuarios
        PuntosAdminRepositorio.apiPrueba = apiPuntos
        SesionActual.usuario = Usuario("u3", "Jefa", "jefatura@cloro.cl", "", Rol.JEFATURA, emptyList())
    }

    @After
    fun tearDown() {
        UsuariosAdminRepositorio.apiPrueba = null
        PuntosAdminRepositorio.apiPrueba = null
        SesionActual.usuario = null
    }

    private fun cuerpo(texto: String): ResponseBody = ResponseBody.create(null, texto)

    private fun errorHttp(codigo: Int, cuerpo: String) =
        HttpException(Response.error<Any>(codigo, cuerpo(cuerpo)))

    // ---------- Usuarios ----------

    @Test
    fun usuariosCrudMandaElIdDelSolicitante() = runTest {
        coEvery { apiUsuarios.listar("u3") } returns listOf(usuarioDto)
        coEvery { apiUsuarios.crear("u3", datosUsuario) } returns usuarioDto
        coEvery { apiUsuarios.actualizar("u3", "u9", datosUsuario) } returns usuarioDto
        coEvery { apiUsuarios.eliminar("u3", "u9") } returns Response.success(Unit)

        assertEquals(listOf(usuarioDto), UsuariosAdminRepositorio.listar().getOrThrow())
        assertEquals(usuarioDto, UsuariosAdminRepositorio.crear(datosUsuario).getOrThrow())
        assertEquals(usuarioDto, UsuariosAdminRepositorio.actualizar("u9", datosUsuario).getOrThrow())
        assertTrue(UsuariosAdminRepositorio.eliminar("u9").isSuccess)
        coVerify { apiUsuarios.eliminar("u3", "u9") }
    }

    @Test
    fun eliminarUsuarioConRespuestaDeErrorFalla() = runTest {
        coEvery { apiUsuarios.eliminar(any(), any()) } returns
            Response.error(403, cuerpo("""{"detail":"Solo jefatura"}"""))

        val resultado = UsuariosAdminRepositorio.eliminar("u9")

        assertEquals("Solo jefatura", resultado.exceptionOrNull()!!.mensajeUsuario())
    }

    @Test
    fun errorDeRedSeDevuelveComoFallo() = runTest {
        coEvery { apiUsuarios.listar(any()) } throws IOException("timeout")

        val resultado = UsuariosAdminRepositorio.listar()

        assertTrue(resultado.exceptionOrNull()!!.mensajeUsuario().startsWith("No hay conexi"))
    }

    // ---------- Puntos ----------

    @Test
    fun puntosCrudFuncionaConLaApi() = runTest {
        coEvery { apiPuntos.listar("g1") } returns listOf(punto)
        coEvery { apiPuntos.crear("u3", datosPunto) } returns punto
        coEvery { apiPuntos.actualizar("u3", "p13", datosPunto) } returns punto
        coEvery { apiPuntos.eliminar("u3", "p13") } returns Response.success(Unit)

        assertEquals(listOf(punto), PuntosAdminRepositorio.listar("g1").getOrThrow())
        assertEquals(punto, PuntosAdminRepositorio.crear(datosPunto).getOrThrow())
        assertEquals(punto, PuntosAdminRepositorio.actualizar("p13", datosPunto).getOrThrow())
        assertTrue(PuntosAdminRepositorio.eliminar("p13").isSuccess)
    }

    @Test
    fun codigoRepetidoDevuelveElDetailDelServidor() = runTest {
        coEvery { apiPuntos.crear(any(), any()) } throws errorHttp(409, """{"detail":"Codigo repetido"}""")

        val resultado = PuntosAdminRepositorio.crear(datosPunto)

        assertEquals("Codigo repetido", resultado.exceptionOrNull()!!.mensajeUsuario())
    }

    @Test
    fun borrarPuntoConMedicionesFalla() = runTest {
        coEvery { apiPuntos.eliminar(any(), any()) } returns
            Response.error(409, cuerpo("""{"detail":"Tiene mediciones"}"""))

        val resultado = PuntosAdminRepositorio.eliminar("p1")

        assertEquals("Tiene mediciones", resultado.exceptionOrNull()!!.mensajeUsuario())
    }

    @Test
    fun errorSinDetailMuestraElCodigo() {
        assertEquals("Error 500 del servidor", errorHttp(500, "no json").mensajeUsuario())
    }

    @Test
    fun otroErrorUsaSuMensaje() {
        assertEquals("raro", Exception("raro").mensajeUsuario())
        assertEquals("Error desconocido", Exception().mensajeUsuario())
    }
}
