package com.example.cloroapp.data.network

import com.example.cloroapp.data.PreferenciasEnMemoria
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test

class ServidorConfigTest {

    private lateinit var prefs: PreferenciasEnMemoria

    @Before
    fun setUp() {
        prefs = PreferenciasEnMemoria()
        ServidorConfig.configurar(prefs)
    }

    @After
    fun tearDown() {
        ServidorConfig.cambiar(ServidorConfig.POR_DEFECTO)
    }

    private fun url(texto: String): HttpUrl = HttpUrl.parse(texto)!!

    @Test
    fun porDefectoApuntaAlEmulador() {
        assertEquals("127.0.0.1", ServidorConfig.host)
    }

    @Test
    fun recuerdaLaDireccionGuardada() {
        ServidorConfig.cambiar("192.168.1.20")

        val otroInicio = PreferenciasEnMemoria().apply { guardar("servidor", prefs.leer("servidor")!!) }
        ServidorConfig.configurar(otroInicio)

        assertEquals("192.168.1.20", ServidorConfig.host)
    }

    @Test
    fun limpiaLoQueEscribeLaPersona() {
        assertEquals("192.168.1.20", ServidorConfig.normalizar("  http://192.168.1.20:8082/api/ "))
        assertEquals("mi-pc.local", ServidorConfig.normalizar("https://mi-pc.local"))
        assertEquals("10.0.0.5", ServidorConfig.normalizar("10.0.0.5"))
    }

    @Test
    fun validaLaDireccion() {
        assertEquals("Escribe la IP de la PC, por ejemplo 192.168.1.20", ServidorConfig.validar("  "))
        assertEquals("La dirección no es válida", ServidorConfig.validar("192.168.1.20 x"))
        assertEquals("La dirección no es válida", ServidorConfig.validar("-mal"))
        assertNull(ServidorConfig.validar("192.168.1.20"))
        assertNull(ServidorConfig.validar("http://10.31.90.129:8081"))
    }

    @Test
    fun conLaDireccionPorDefectoNoCambiaNadaDeLaUrl() {
        val original = url("http://127.0.0.1:8082/api/granjas/resumen")
        assertSame(original, ServidorConfig.reescribir(original))
    }

    @Test
    fun conUnaIpCambiaSoloElHostYMantienePuertoYRuta() {
        ServidorConfig.cambiar("192.168.1.20")

        val nueva = ServidorConfig.reescribir(url("http://127.0.0.1:8081/api/usuarios/login"))

        assertEquals("http://192.168.1.20:8081/api/usuarios/login", nueva.toString())
    }

    @Test
    fun noTocaLasUrlsDeOtrosServidores() {
        ServidorConfig.cambiar("192.168.1.20")
        val clima = url("https://api.open-meteo.com/v1/forecast?latitude=-33.6")

        assertSame(clima, ServidorConfig.reescribir(clima))
    }

    @Test
    fun elInterceptorEnviaLaPeticionALaIpConfigurada() {
        ServidorConfig.cambiar("10.31.90.129")
        val enviada = slot<Request>()
        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns Request.Builder().url("http://127.0.0.1:8082/api/granjas").build()
        every { chain.proceed(capture(enviada)) } returns mockk<Response>()

        ServidorConfig.interceptor.intercept(chain)

        assertEquals("http://10.31.90.129:8082/api/granjas", enviada.captured.url().toString())
    }

    @Test
    fun elInterceptorDejaPasarIgualLaPeticionSinCambios() {
        val original = Request.Builder().url("http://127.0.0.1:8082/api/granjas").build()
        val enviada = slot<Request>()
        val chain = mockk<Interceptor.Chain>()
        every { chain.request() } returns original
        every { chain.proceed(capture(enviada)) } returns mockk<Response>()

        ServidorConfig.interceptor.intercept(chain)

        assertSame(original, enviada.captured)
    }
}
