package com.example.cloroapp.data.network

import com.example.cloroapp.data.model.EstadoCloro
import com.example.cloroapp.data.model.GranjaEntity
import com.example.cloroapp.data.model.Rol
import com.example.cloroapp.data.model.TipoDesviacion
import com.example.cloroapp.data.model.TipoPunto
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DtosTest {

    private val gson = Gson()

    // ---------- Lectura del JSON real de los microservicios (camelCase) ----------

    @Test
    fun leeElResumenDeGranjasComoLoMandaMedicionService() {
        val json = """
            [{"id":"g1","nombre":"Granja Norte","puntos":[
              {"id":"p1","codigo":"N-TQ-01","nombre":"Tanque principal","tipo":"TANQUE",
               "ubicacion":"Sala de bombas","cloroLibre":4.2,"fecha":"01-12-2026","hora":"12:34",
               "estado":"NORMAL","desviacion":"NINGUNA"}]}]
        """.trimIndent()

        val granjas = gson.fromJson(json, Array<GranjaDto>::class.java).map { it.aModelo() }

        val punto = granjas.single().puntos.single()
        assertEquals("Granja Norte", granjas.single().nombre)
        assertEquals(TipoPunto.TANQUE, punto.tipo)
        assertEquals(4.2, punto.cloroLibre, 0.0)
        assertEquals(EstadoCloro.NORMAL, punto.estado)
    }

    @Test
    fun leeElUsuarioDelLoginSinClave() {
        val json = """{"id":"u2","nombre":"Luis Soto","correo":"supervisor@cloro.cl",
            "rol":"SUPERVISOR","granjasAsignadas":["g1","g2"]}"""

        val usuario = gson.fromJson(json, UsuarioDto::class.java).aModelo()

        assertEquals(Rol.SUPERVISOR, usuario.rol)
        assertEquals(listOf("g1", "g2"), usuario.granjasAsignadas)
        assertEquals("", usuario.clave)
    }

    @Test
    fun leeLaRespuestaDeRegistrarMedicionConYSinAlerta() {
        val conAlerta = gson.fromJson(
            """{"mensaje":"ok","datos":{"estado":"ADVERTENCIA"},
               "alerta":{"id":"a1","idPunto":"p3","idGranja":"g1","gravedad":"ADVERTENCIA",
               "desviacion":"INSUFICIENTE","nivelCloro":2.5,"estado":"ABIERTA","fechaHora":"2026-12-01 10:00:00"}}""",
            RespuestaMedicionDto::class.java
        )
        val sinAlerta = gson.fromJson("""{"datos":{"estado":"NORMAL"},"alerta":null}""", RespuestaMedicionDto::class.java)

        assertEquals("ADVERTENCIA", conAlerta.datos.estado)
        assertEquals("p3", conAlerta.alerta!!.idPunto)
        assertNull(sinAlerta.alerta)
    }

    @Test
    fun elCuerpoDeLasPeticionesSaleEnCamelCase() {
        val json = gson.toJson(MedicionRequest("p3", 4.0, null))
        assertTrue(json.contains("\"idPunto\":\"p3\""))
        assertTrue(json.contains("\"nivelCloro\":4.0"))

        assertTrue(gson.toJson(AccionRequest("p3", "u2", "AJUSTE", "Ajuste")).contains("\"idUsuario\":\"u2\""))
        assertTrue(gson.toJson(CierreRequest("u2")).contains("\"idUsuario\":\"u2\""))
        assertTrue(gson.toJson(LoginRequest("a@b.cl", "1234")).contains("\"correo\":\"a@b.cl\""))
    }

    // ---------- Conversión DTO -> modelo ----------

    private fun alerta(gravedad: String, desviacion: String) = AlertaDto(
        "a1", "p3", "g1", gravedad, desviacion, 1.5, "ABIERTA", "2026-12-01 10:00:00"
    )

    @Test
    fun alertaConvierteSusEnumeracionesSinImportarMayusculas() {
        val modelo = alerta("critico", "insuficiente").aModelo(tieneAccion = true)

        assertEquals(EstadoCloro.CRITICO, modelo.gravedad)
        assertEquals(TipoDesviacion.INSUFICIENTE, modelo.desviacion)
        assertTrue(modelo.tieneAccion)
        assertEquals("g1", modelo.idGranja)
    }

    @Test
    fun alertaConValoresDesconocidosUsaValoresSeguros() {
        val modelo = alerta("RARO", "OTRA").aModelo(tieneAccion = false)

        assertEquals(EstadoCloro.ADVERTENCIA, modelo.gravedad)
        assertEquals(TipoDesviacion.NINGUNA, modelo.desviacion)
        assertFalse(modelo.tieneAccion)
    }

    @Test
    fun puntoConTipoDesconocidoQuedaComoLinea() {
        val p = PuntoDto("p1", "X", "Punto", "DESCONOCIDO", "Patio", 3.5, "01-12-2026", "10:00").aModelo()
        assertEquals(TipoPunto.LINEA, p.tipo)

        val bebedero = PuntoDto("p2", "Y", "Bebedero", "bebedero", "Galpón", 3.5, "01-12-2026", "10:00").aModelo()
        assertEquals(TipoPunto.BEBEDERO, bebedero.tipo)
    }

    @Test
    fun usuarioConRolDeJefatura() {
        val u = UsuarioDto("u3", "Carla Mora", "jefatura@cloro.cl", "JEFATURA", listOf("g1", "g2", "g3")).aModelo()
        assertEquals(Rol.JEFATURA, u.rol)
        assertEquals("u3", u.id)
    }

    @Test
    fun usuarioConRolDeAdministrador() {
        val u = UsuarioDto("u4", "Diego Rojas", "admin@cloro.cl", "ADMINISTRADOR", listOf("g1")).aModelo()
        assertEquals(Rol.ADMINISTRADOR, u.rol)
    }

    @Test
    fun rolDesconocidoNoCaeLaAppYQuedaComoOperario() {
        val u = UsuarioDto("u9", "Nuevo", "nuevo@cloro.cl", "INVITADO", emptyList()).aModelo()
        assertEquals(Rol.OPERARIO, u.rol)
    }

    @Test
    fun accionYMedicionGuardanSusDatos() {
        val accion = AccionDto("ac1", "p3", null, "AJUSTE", "Ajuste", "Luis", "SUPERVISOR", "01-12-2026", "10:00")
        val medicion = MedicionDto(4.0, "2026-12-01 10:00:00")
        val granja = GranjaEntity("g1", "Norte")

        assertNull(accion.idAlerta)
        assertEquals("SUPERVISOR", accion.rol)
        assertEquals(4.0, medicion.nivelCloro, 0.0)
        assertEquals("Norte", granja.nombre)
    }
}
