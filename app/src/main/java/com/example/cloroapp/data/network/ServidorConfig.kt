package com.example.cloroapp.data.network

import com.example.cloroapp.data.Preferencias
import okhttp3.HttpUrl
import okhttp3.Interceptor

/**
 * Dirección de la PC donde corren los microservicios.
 *
 * - En el emulador (o un celular por USB con `adb reverse`) se usa 127.0.0.1.
 * - En un celular por Wi-Fi se escribe la IP de la PC (por ejemplo 192.168.1.20),
 *   que debe estar en la misma red.
 *
 * Retrofit sigue armando las URLs con 127.0.0.1; este interceptor de OkHttp
 * cambia esa dirección por la configurada justo antes de enviar cada petición.
 * Así no hay que tocar las interfaces de Retrofit.
 */
object ServidorConfig {
    const val POR_DEFECTO = "127.0.0.1"
    private const val CLAVE = "servidor"
    private val REGEX_HOST = Regex("^[A-Za-z0-9]([A-Za-z0-9.-]*[A-Za-z0-9])?$")

    @Volatile
    var host: String = POR_DEFECTO
        private set

    private var prefs: Preferencias? = null

    fun configurar(prefs: Preferencias) {
        this.prefs = prefs
        host = prefs.leer(CLAVE) ?: POR_DEFECTO
    }

    // Acepta lo que la persona escriba: "http://192.168.1.20:8082/" -> "192.168.1.20"
    fun normalizar(texto: String): String =
        texto.trim()
            .removePrefix("http://").removePrefix("https://")
            .substringBefore("/")
            .substringBefore(":")

    // Devuelve el mensaje de error, o null si la dirección sirve
    fun validar(texto: String): String? {
        val limpio = normalizar(texto)
        return when {
            limpio.isEmpty() -> "Escribe la IP de la PC, por ejemplo 192.168.1.20"
            !REGEX_HOST.matches(limpio) -> "La dirección no es válida"
            else -> null
        }
    }

    fun cambiar(texto: String) {
        val limpio = normalizar(texto).ifEmpty { POR_DEFECTO }
        host = limpio
        prefs?.guardar(CLAVE, limpio)
    }

    // Cambia 127.0.0.1 por la dirección configurada; las demás URLs (Open-Meteo) no se tocan
    fun reescribir(url: HttpUrl): HttpUrl {
        val destino = host
        if (url.host() != POR_DEFECTO || destino == POR_DEFECTO) return url
        return url.newBuilder().host(destino).build()
    }

    val interceptor = Interceptor { chain ->
        val original = chain.request()
        val url = reescribir(original.url())
        if (url == original.url()) chain.proceed(original)
        else chain.proceed(original.newBuilder().url(url).build())
    }
}
