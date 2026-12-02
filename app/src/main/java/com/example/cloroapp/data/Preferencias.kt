package com.example.cloroapp.data

import android.content.SharedPreferences

// Almacén chico de clave/valor que usa el Repositorio. Es una interfaz para que
// las pruebas unitarias puedan usar uno en memoria en vez de SharedPreferences.
interface Preferencias {
    fun leer(clave: String): String?
    fun guardar(clave: String, valor: String)
    fun leerConjunto(clave: String): Set<String>
    fun guardarConjunto(clave: String, valores: Set<String>)
    fun borrar(vararg claves: String)
}

// Implementación real, sobre las SharedPreferences de Android
class PreferenciasAndroid(private val prefs: SharedPreferences) : Preferencias {
    override fun leer(clave: String): String? = prefs.getString(clave, null)

    override fun guardar(clave: String, valor: String) {
        prefs.edit().putString(clave, valor).apply()
    }

    override fun leerConjunto(clave: String): Set<String> =
        prefs.getStringSet(clave, emptySet()) ?: emptySet()

    override fun guardarConjunto(clave: String, valores: Set<String>) {
        prefs.edit().putStringSet(clave, valores).apply()
    }

    override fun borrar(vararg claves: String) {
        val editor = prefs.edit()
        claves.forEach { editor.remove(it) }
        editor.apply()
    }
}

// Implementación en memoria: la usan las pruebas (y sirve si no hay Context)
class PreferenciasEnMemoria : Preferencias {
    private val textos = mutableMapOf<String, String>()
    private val conjuntos = mutableMapOf<String, Set<String>>()

    override fun leer(clave: String): String? = textos[clave]
    override fun guardar(clave: String, valor: String) { textos[clave] = valor }
    override fun leerConjunto(clave: String): Set<String> = conjuntos[clave] ?: emptySet()
    override fun guardarConjunto(clave: String, valores: Set<String>) { conjuntos[clave] = valores }
    override fun borrar(vararg claves: String) {
        claves.forEach { textos.remove(it); conjuntos.remove(it) }
    }
}
