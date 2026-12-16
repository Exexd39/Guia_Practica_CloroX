package com.example.cloroapp.data

import com.example.cloroapp.data.local.PendienteDao
import com.example.cloroapp.data.local.PuntoDao
import com.example.cloroapp.data.model.EstadoCloro
import com.example.cloroapp.data.model.Granja
import com.example.cloroapp.data.model.PendienteEntity
import com.example.cloroapp.data.model.PuntoEntity
import com.example.cloroapp.data.model.Rol
import com.example.cloroapp.data.model.SesionActual
import com.example.cloroapp.data.model.Usuario
import com.example.cloroapp.data.network.AccionDto
import com.example.cloroapp.data.network.AccionRequest
import com.example.cloroapp.data.network.AlertaDto
import com.example.cloroapp.data.network.CierreRequest
import com.example.cloroapp.data.network.CloroApiService
import com.example.cloroapp.data.network.GranjaDto
import com.example.cloroapp.data.network.LoginRequest
import com.example.cloroapp.data.network.MedicionDto
import com.example.cloroapp.data.network.MedicionRequest
import com.example.cloroapp.data.network.MedicionResultadoDto
import com.example.cloroapp.data.network.PuntoDto
import com.example.cloroapp.data.network.RespuestaMedicionDto
import com.example.cloroapp.data.network.UsuarioDto
import com.google.gson.JsonSyntaxException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType
import okhttp3.ResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.util.Calendar

class RepositorioCloroTest {

    private lateinit var api: CloroApiService
    private lateinit var puntoDao: PuntoDao
    private lateinit var pendienteDao: PendienteDao
    private lateinit var prefs: PreferenciasEnMemoria
    private lateinit var repo: RepositorioCloro

    // Hora fija: 1 de diciembre de 2026, 10:15:30
    private val ahora = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 1, 10, 15, 30) }.time

    private val supervisor = Usuario("u2", "Luis Soto", "supervisor@cloro.cl", "", Rol.SUPERVISOR, listOf("g1", "g2"))

    @Before
    fun setUp() {
        api = mockk()
        puntoDao = mockk(relaxed = true)
        pendienteDao = mockk(relaxed = true)
        prefs = PreferenciasEnMemoria()
        coEvery { pendienteDao.obtenerTodas() } returns emptyList()
        coEvery { puntoDao.obtenerTodos() } returns emptyList()
        repo = RepositorioCloro(crearApi = { api }, reloj = { ahora })
        repo.configurar(puntoDao, pendienteDao, prefs)
    }

    @After
    fun tearDown() {
        SesionActual.usuario = null
    }

    // ---------- Ayudas ----------

    private fun errorHttp(codigo: Int, cuerpo: String = """{"detail":"Mensaje del servidor"}"""): HttpException =
        HttpException(Response.error<Any>(codigo, ResponseBody.create(MediaType.parse("application/json"), cuerpo)))

    private fun puntoDto(id: String, cloro: Double) =
        PuntoDto(id, "C-$id", "Punto $id", "TANQUE", "Sala", cloro, "01-12-2026", "10:00")

    private val resumen = listOf(
        GranjaDto("g1", "Granja Norte", listOf(puntoDto("p1", 4.2), puntoDto("p3", 1.5))),
        GranjaDto("g2", "Granja Sur", listOf(puntoDto("p5", 4.8)))
    )

    private fun alertaDto(id: String, idPunto: String, idGranja: String, gravedad: String, desviacion: String = "INSUFICIENTE") =
        AlertaDto(id, idPunto, idGranja, gravedad, desviacion, 1.5, "ABIERTA", "2026-12-01 10:00:00")

    // ---------- Configuración ----------

    @Test
    fun alConfigurarMuestraLaUltimaSincronizacionGuardada() {
        val guardadas = PreferenciasEnMemoria().apply { guardar("ultima_sync", "30-11-2026 09:00") }
        val otro = RepositorioCloro(crearApi = { api })

        assertFalse(otro.estaConfigurado)
        otro.configurar(null, null, guardadas)

        assertTrue(otro.estaConfigurado)
        assertEquals("30-11-2026 09:00", otro.estado.value.ultimaActualizacion)
    }

    // ---------- Login ----------

    @Test
    fun loginCorrectoDevuelveElUsuarioYRecuerdaSuRolYGranjas() = runTest {
        coEvery { api.login(LoginRequest("supervisor@cloro.cl", "1234")) } returns
            UsuarioDto("u2", "Luis Soto", "supervisor@cloro.cl", "SUPERVISOR", listOf("g1", "g2"))

        val resultado = repo.login("  supervisor@cloro.cl ", "1234")

        assertEquals("u2", resultado.getOrThrow().id)
        assertEquals("SUPERVISOR", prefs.leer("rol"))
        assertEquals(setOf("g1", "g2"), prefs.leerConjunto("granjas"))
    }

    @Test
    fun loginConClaveIncorrectaDiceCredencialesIncorrectas() = runTest {
        coEvery { api.login(any()) } throws errorHttp(401)

        val resultado = repo.login("supervisor@cloro.cl", "9999")

        assertEquals("Correo o contraseña incorrectos", resultado.exceptionOrNull()?.message)
        assertNull(prefs.leer("rol"))
    }

    @Test
    fun loginConOtroErrorDelServidorMuestraElDetalle() = runTest {
        coEvery { api.login(any()) } throws errorHttp(500, """{"detail":"Base de datos caída"}""")

        val resultado = repo.login("supervisor@cloro.cl", "1234")

        assertEquals("usuario-service respondió 500: Base de datos caída", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun loginSinConexionUsaLosUsuariosLocales() = runTest {
        coEvery { api.login(any()) } throws IOException("sin red")

        val resultado = repo.login("operario@cloro.cl", "1234")

        assertEquals(Rol.OPERARIO, resultado.getOrThrow().rol)
        assertEquals("OPERARIO", prefs.leer("rol"))
    }

    @Test
    fun loginSinConexionYUsuarioDesconocidoFalla() = runTest {
        coEvery { api.login(any()) } throws IOException("sin red")

        val resultado = repo.login("nadie@cloro.cl", "1234")

        assertEquals("Sin conexión con el servidor", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun loginConRespuestaInesperadaNoCierraLaApp() = runTest {
        coEvery { api.login(any()) } throws JsonSyntaxException("JSON roto")

        val resultado = repo.login("supervisor@cloro.cl", "1234")

        assertEquals("Respuesta inesperada del login: JSON roto", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun cerrarSesionOlvidaRolYGranjas() = runTest {
        prefs.guardar("rol", "SUPERVISOR")
        prefs.guardarConjunto("granjas", setOf("g1"))

        repo.cerrarSesion()

        assertNull(prefs.leer("rol"))
        assertTrue(prefs.leerConjunto("granjas").isEmpty())
    }

    // ---------- Registrar medición ----------

    @Test
    fun medicionConConexionDevuelveElEstadoYSiHuboAlerta() = runTest {
        coEvery { api.registrarMedicion(MedicionRequest("p3", 2.5, null)) } returns
            RespuestaMedicionDto(MedicionResultadoDto("ADVERTENCIA"), alertaDto("a1", "p3", "g1", "ADVERTENCIA"))
        coEvery { api.obtenerResumenGranjas() } returns resumen

        val resultado = repo.registrarMedicion("p3", 2.5).getOrThrow()

        assertEquals(EstadoCloro.ADVERTENCIA, resultado.estado)
        assertTrue(resultado.hayAlerta)
        assertFalse(resultado.pendiente)
        assertEquals(2, repo.granjas.value.size)   // recargó las granjas
    }

    @Test
    fun medicionRechazadaPorElServidorMuestraSuMensaje() = runTest {
        coEvery { api.registrarMedicion(any()) } throws errorHttp(422, """{"detail":"nivelCloro debe estar entre 0 y 20"}""")

        val resultado = repo.registrarMedicion("p3", 25.0)

        assertEquals("nivelCloro debe estar entre 0 y 20", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun errorSinCuerpoJsonUsaUnMensajeGenerico() = runTest {
        coEvery { api.registrarMedicion(any()) } throws errorHttp(500, "Internal Server Error")

        val resultado = repo.registrarMedicion("p3", 4.0)

        assertEquals("El servidor respondió con error (500)", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun medicionSinConexionQuedaPendienteConLaHoraEnQueSeMidio() = runTest {
        val guardada = slot<PendienteEntity>()
        coEvery { api.registrarMedicion(any()) } throws IOException("sin red")
        coEvery { pendienteDao.guardar(capture(guardada)) } returns 1L
        coEvery { pendienteDao.obtenerTodas() } returns listOf(PendienteEntity(1, "p3", 4.0, "2026-12-01 10:15:30"))

        val resultado = repo.registrarMedicion("p3", 4.0).getOrThrow()

        assertTrue(resultado.pendiente)
        assertNull(resultado.estado)
        assertEquals("p3", guardada.captured.idPunto)
        assertEquals("2026-12-01 10:15:30", guardada.captured.fechaHora)
        assertEquals(1, repo.pendientes.value)
    }

    @Test
    fun medicionSinConexionYSinBaseLocalFalla() = runTest {
        val sinRoom = RepositorioCloro(crearApi = { api })
        coEvery { api.registrarMedicion(any()) } throws IOException("sin red")

        val resultado = sinRoom.registrarMedicion("p3", 4.0)

        assertEquals("No se pudo guardar la medición en el celular", resultado.exceptionOrNull()?.message)
    }

    // ---------- Sincronizar pendientes ----------

    @Test
    fun alVolverLaConexionSeEnvianYBorranLasPendientes() = runTest {
        val pendiente = PendienteEntity(7, "p3", 4.0, "2026-12-01 08:00:00")
        coEvery { pendienteDao.obtenerTodas() } returnsMany listOf(listOf(pendiente), emptyList())
        coEvery { api.registrarMedicion(any()) } returns RespuestaMedicionDto(MedicionResultadoDto("NORMAL"), null)

        repo.sincronizarPendientes()

        coVerify { api.registrarMedicion(MedicionRequest("p3", 4.0, "2026-12-01 08:00:00")) }
        coVerify { pendienteDao.borrar(7) }
        assertEquals(0, repo.pendientes.value)
    }

    @Test
    fun unaPendienteRechazadaPorElServidorSeDescarta() = runTest {
        coEvery { pendienteDao.obtenerTodas() } returns listOf(PendienteEntity(8, "p999", 4.0, "2026-12-01 08:00:00"))
        coEvery { api.registrarMedicion(any()) } throws errorHttp(404)

        repo.sincronizarPendientes()

        coVerify { pendienteDao.borrar(8) }
    }

    @Test
    fun siSigueSinConexionLasPendientesSeQuedan() = runTest {
        val pendientes = listOf(PendienteEntity(1, "p1", 4.0, "a"), PendienteEntity(2, "p2", 4.0, "b"))
        coEvery { pendienteDao.obtenerTodas() } returns pendientes
        coEvery { api.registrarMedicion(any()) } throws IOException("sin red")

        repo.sincronizarPendientes()

        coVerify(exactly = 1) { api.registrarMedicion(any()) }   // se detiene en la primera
        coVerify(exactly = 0) { pendienteDao.borrar(any()) }
        assertEquals(2, repo.pendientes.value)
    }

    @Test
    fun sinBaseLocalNoHayNadaQueSincronizar() = runTest {
        RepositorioCloro(crearApi = { api }).sincronizarPendientes()
        coVerify(exactly = 0) { api.registrarMedicion(any()) }
    }

    // ---------- Historial ----------

    @Test
    fun historialDevuelveLosValoresDelPeriodo() = runTest {
        coEvery { api.obtenerMediciones("p1", "24h") } returns
            listOf(MedicionDto(4.0, "a"), MedicionDto(4.5, "b"))

        assertEquals(listOf(4.0, 4.5), repo.cargarHistorial("p1", "24h").getOrThrow())
    }

    @Test
    fun historialSinConexionUsaElYaDescargado() = runTest {
        coEvery { api.obtenerMediciones("p1", "7d") } returns listOf(MedicionDto(3.9, "a")) andThenThrows IOException("sin red")

        repo.cargarHistorial("p1", "7d")
        val sinRed = repo.cargarHistorial("p1", "7d")

        assertEquals(listOf(3.9), sinRed.getOrThrow())
    }

    @Test
    fun historialSinConexionYSinDescargarFalla() = runTest {
        coEvery { api.obtenerMediciones(any(), any()) } throws IOException("sin red")

        val resultado = repo.cargarHistorial("p1", "30d")

        assertEquals("Sin conexión: este historial aún no se ha descargado", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun historialConErrorDelServidorMuestraElCodigo() = runTest {
        coEvery { api.obtenerMediciones(any(), any()) } throws errorHttp(422)

        val resultado = repo.cargarHistorial("p1", "1año")

        assertEquals("El servidor respondió con error (422)", resultado.exceptionOrNull()?.message)
    }

    // ---------- Cargar granjas ----------

    @Test
    fun cargarGranjasDescargaGuardaEnElCelularYMarcaLaHora() = runTest {
        coEvery { api.obtenerResumenGranjas() } returns resumen
        val filas = slot<List<PuntoEntity>>()
        coEvery { puntoDao.guardar(capture(filas)) } returns listOf(1L, 2L, 3L)

        val resultado = repo.cargarGranjas()

        assertTrue(resultado.isSuccess)
        assertEquals(listOf("g1", "g2"), repo.granjas.value.map { it.id })
        assertEquals(3, filas.captured.size)
        assertEquals("Granja Norte", filas.captured.first().nombreGranja)
        assertEquals("01-12-2026 10:15", prefs.leer("ultima_sync"))
        assertEquals("01-12-2026 10:15", repo.estado.value.ultimaActualizacion)
        assertFalse(repo.estado.value.cargando)
        assertNull(repo.estado.value.error)
    }

    @Test
    fun sinConexionMuestraLasGranjasGuardadasYUnMensajeSimple() = runTest {
        coEvery { puntoDao.obtenerTodos() } returns listOf(
            PuntoEntity("p1", "g1", "Granja Norte", "N-TQ-01", "Tanque", "TANQUE", "Sala", 4.2, "30-11-2026", "09:00"),
            PuntoEntity("p2", "g1", "Granja Norte", "N-LI-01", "Línea", "LINEA", "Galpón", 3.6, "30-11-2026", "09:00")
        )
        coEvery { api.obtenerResumenGranjas() } throws IOException("sin red")

        val resultado = repo.cargarGranjas()

        assertTrue(resultado.isFailure)
        assertEquals("No pudimos conectar con el servidor", repo.estado.value.error)
        assertEquals(1, repo.granjas.value.size)
        assertEquals(2, repo.granjas.value.single().puntos.size)
    }

    @Test
    fun cargarGranjasConErrorDelServidorMuestraElCodigo() = runTest {
        coEvery { api.obtenerResumenGranjas() } throws errorHttp(503)

        repo.cargarGranjas()

        assertEquals("El servidor respondió con error (503)", repo.estado.value.error)
    }

    @Test
    fun cargarGranjasConJsonInesperadoNoCierraLaApp() = runTest {
        coEvery { api.obtenerResumenGranjas() } throws JsonSyntaxException("campo raro")

        val resultado = repo.cargarGranjas()

        assertEquals("No se pudieron leer las granjas: campo raro", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun buscarPuntoDevuelveSuGranjaONullSiNoExiste() = runTest {
        coEvery { api.obtenerResumenGranjas() } returns resumen
        repo.cargarGranjas()

        val encontrado = repo.buscarPunto("p5", repo.granjas.value)

        assertEquals("g2", encontrado?.first?.id)
        assertEquals("p5", encontrado?.second?.id)
        assertNull(repo.buscarPunto("p99", repo.granjas.value))
    }

    // ---------- Alertas ----------

    @Test
    fun cargarAlertasMarcaLasQueYaTienenAccion() = runTest {
        coEvery { api.obtenerAcciones(null) } returns listOf(
            AccionDto("ac1", "p3", "a1", "AJUSTE", "Ajuste", "Luis", "SUPERVISOR", "01-12-2026", "10:00"),
            AccionDto("ac2", "p4", null, "REVISION", "Revisión", "Ana", "OPERARIO", "01-12-2026", "10:05")
        )
        coEvery { api.obtenerAlertas("ABIERTA") } returns listOf(
            alertaDto("a1", "p3", "g1", "ADVERTENCIA"),
            alertaDto("a2", "p8", "g2", "CRITICO")
        )

        assertTrue(repo.cargarAlertas().isSuccess)

        val alertas = repo.alertas.value
        assertTrue(alertas.first { it.id == "a1" }.tieneAccion)
        assertFalse(alertas.first { it.id == "a2" }.tieneAccion)
    }

    @Test
    fun cargarAlertasInformaLosErrores() = runTest {
        coEvery { api.obtenerAcciones(null) } throws errorHttp(500, """{"detail":"Error interno"}""") andThenThrows IOException("x")

        assertEquals("Error interno", repo.cargarAlertas().exceptionOrNull()?.message)
        assertEquals("Sin conexión con el servidor", repo.cargarAlertas().exceptionOrNull()?.message)
    }

    // ---------- Acciones correctivas ----------

    @Test
    fun cargarAccionesLasDejaDeLaMasNuevaALaMasAntigua() = runTest {
        coEvery { api.obtenerAcciones("p3") } returns listOf(
            AccionDto("ac1", "p3", "a1", "AJUSTE", "Primera", "Luis", "SUPERVISOR", "01-12-2026", "09:00"),
            AccionDto("ac2", "p3", "a1", "REVISION", "Segunda", "Ana", "OPERARIO", "01-12-2026", "11:00")
        )

        val lista = repo.cargarAcciones("p3").getOrThrow()

        assertEquals(listOf("Segunda", "Primera"), lista.map { it.observaciones })
        assertEquals("01-12-2026 11:00", lista.first().fecha)
        assertEquals("OPERARIO", lista.first().rol)
    }

    @Test
    fun cargarAccionesInformaLosErrores() = runTest {
        coEvery { api.obtenerAcciones("p3") } throws errorHttp(404, """{"detail":"El punto no existe"}""") andThenThrows IOException("x")

        assertEquals("El punto no existe", repo.cargarAcciones("p3").exceptionOrNull()?.message)
        assertEquals("Sin conexión con el servidor", repo.cargarAcciones("p3").exceptionOrNull()?.message)
    }

    @Test
    fun registrarAccionSinSesionNoLlamaAlServidor() = runTest {
        val resultado = repo.registrarAccion("p3", "AJUSTE", "Ajuste del dosificador")

        assertEquals("No hay sesión iniciada", resultado.exceptionOrNull()?.message)
        coVerify(exactly = 0) { api.registrarAccion(any()) }
    }

    @Test
    fun registrarAccionEnviaElUsuarioEnSesionYRecargaLasAlertas() = runTest {
        SesionActual.usuario = supervisor
        coEvery { api.registrarAccion(any()) } returns
            AccionDto("ac1", "p3", "a1", "AJUSTE", "Ajuste", "Luis", "SUPERVISOR", "01-12-2026", "10:00")
        coEvery { api.obtenerAcciones(null) } returns emptyList()
        coEvery { api.obtenerAlertas("ABIERTA") } returns emptyList()

        assertTrue(repo.registrarAccion("p3", "AJUSTE", "Ajuste").isSuccess)

        coVerify { api.registrarAccion(AccionRequest("p3", "u2", "AJUSTE", "Ajuste")) }
        coVerify { api.obtenerAlertas("ABIERTA") }
    }

    @Test
    fun registrarAccionInformaLosErrores() = runTest {
        SesionActual.usuario = supervisor
        coEvery { api.registrarAccion(any()) } throws errorHttp(422, """{"detail":"Observaciones muy cortas"}""") andThenThrows IOException("x")

        assertEquals("Observaciones muy cortas", repo.registrarAccion("p3", "AJUSTE", "ok").exceptionOrNull()?.message)
        assertEquals("Sin conexión: la acción no se guardó", repo.registrarAccion("p3", "AJUSTE", "Ajuste").exceptionOrNull()?.message)
    }

    // ---------- Cerrar alerta ----------

    @Test
    fun cerrarAlertaSinSesionFalla() = runTest {
        assertEquals("No hay sesión iniciada", repo.cerrarAlerta("a1").exceptionOrNull()?.message)
    }

    @Test
    fun cerrarAlertaEnviaQuienLaCierra() = runTest {
        SesionActual.usuario = supervisor
        coEvery { api.cerrarAlerta("a1", CierreRequest("u2")) } returns alertaDto("a1", "p3", "g1", "ADVERTENCIA")
        coEvery { api.obtenerAcciones(null) } returns emptyList()
        coEvery { api.obtenerAlertas("ABIERTA") } returns emptyList()

        assertTrue(repo.cerrarAlerta("a1").isSuccess)
        assertTrue(repo.alertas.value.isEmpty())
    }

    @Test
    fun cerrarAlertaMuestraElMotivoDelRechazo() = runTest {
        SesionActual.usuario = supervisor
        coEvery { api.cerrarAlerta(any(), any()) } throws
            errorHttp(409, """{"detail":"Se necesita una nueva medición dentro del rango normal"}""") andThenThrows IOException("x")

        assertEquals("Se necesita una nueva medición dentro del rango normal", repo.cerrarAlerta("a1").exceptionOrNull()?.message)
        assertEquals("Sin conexión: no se pudo cerrar la alerta", repo.cerrarAlerta("a1").exceptionOrNull()?.message)
    }

    // ---------- Notificaciones de alertas críticas ----------

    private fun prepararAlertasCriticas() {
        coEvery { api.obtenerAcciones(null) } returns emptyList()
        coEvery { api.obtenerAlertas("ABIERTA") } returns listOf(
            alertaDto("a1", "p3", "g1", "CRITICO", "INSUFICIENTE"),   // mía, crítica
            alertaDto("a2", "p4", "g1", "ADVERTENCIA"),               // no es crítica
            alertaDto("a3", "p9", "g3", "CRITICO", "EXCESIVO")        // granja ajena
        )
        coEvery { api.obtenerResumenGranjas() } returns resumen
    }

    @Test
    fun avisaSoloLasCriticasDeMisGranjasYUnaSolaVez() = runTest {
        prepararAlertasCriticas()
        repo.cargarGranjas()
        prefs.guardar("rol", "OPERARIO")
        prefs.guardarConjunto("granjas", setOf("g1"))
        val avisos = mutableListOf<String>()

        repo.revisarAlertasCriticas { _, titulo, texto -> avisos += "$titulo|$texto" }
        repo.revisarAlertasCriticas { _, titulo, texto -> avisos += "$titulo|$texto" }

        assertEquals(1, avisos.size)
        assertEquals("Alerta crítica de cloro|Granja Norte · Punto p3: 1.50 mg/L (cloro insuficiente)", avisos.single().replace(',', '.'))
        assertEquals(setOf("a1"), prefs.leerConjunto("notificadas"))
    }

    @Test
    fun siNoConoceElPuntoAvisaConSuId() = runTest {
        prepararAlertasCriticas()
        prefs.guardar("rol", "SUPERVISOR")
        prefs.guardarConjunto("granjas", setOf("g3"))
        val avisos = mutableListOf<String>()

        repo.revisarAlertasCriticas { _, _, texto -> avisos += texto }

        assertTrue(avisos.single().startsWith("p9:"))
        assertTrue(avisos.single().endsWith("(cloro excesivo)"))
    }

    @Test
    fun jefaturaSinSesionOSinServidorNoRecibenAvisos() = runTest {
        var avisos = 0
        val contar: (Int, String, String) -> Unit = { _, _, _ -> avisos++ }

        repo.revisarAlertasCriticas(contar)                       // sin sesión guardada
        prefs.guardar("rol", "JEFATURA")
        repo.revisarAlertasCriticas(contar)                       // jefatura solo consulta
        prefs.guardar("rol", "ADMINISTRADOR")
        repo.revisarAlertasCriticas(contar)                       // el administrador tampoco
        prefs.guardar("rol", "OPERARIO")
        coEvery { api.obtenerAcciones(null) } throws IOException("sin red")
        repo.revisarAlertasCriticas(contar)                       // sin servidor
        RepositorioCloro(crearApi = { api }).revisarAlertasCriticas(contar)   // sin configurar

        assertEquals(0, avisos)
    }

    // ---------- Preferencias ----------

    @Test
    fun preferenciasAndroidUsaLasSharedPreferences() {
        val editor = mockk<android.content.SharedPreferences.Editor>(relaxed = true)
        val shared = mockk<android.content.SharedPreferences>()
        every { shared.edit() } returns editor
        every { editor.putString(any(), any()) } returns editor
        every { editor.putStringSet(any(), any()) } returns editor
        every { editor.remove(any()) } returns editor
        every { shared.getString("rol", null) } returns "SUPERVISOR"
        every { shared.getStringSet("granjas", emptySet()) } returns null
        val android = PreferenciasAndroid(shared)

        android.guardar("rol", "SUPERVISOR")
        android.guardarConjunto("granjas", setOf("g1"))
        android.borrar("rol", "granjas")

        assertEquals("SUPERVISOR", android.leer("rol"))
        assertTrue(android.leerConjunto("granjas").isEmpty())
        verify { editor.putString("rol", "SUPERVISOR") }
        verify { editor.remove("rol") }
        verify { editor.remove("granjas") }
        verify(exactly = 3) { editor.apply() }
    }
}
