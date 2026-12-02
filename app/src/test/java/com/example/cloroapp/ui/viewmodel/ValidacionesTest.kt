package com.example.cloroapp.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacionesTest {

    // ---------- correo ----------

    @Test
    fun correoVacioPideIngresarlo() {
        assertEquals("Ingresa tu correo", Validaciones.correo(""))
        assertEquals("Ingresa tu correo", Validaciones.correo("   "))
    }

    @Test
    fun correoSinFormatoValidoEsRechazado() {
        val error = "El correo no tiene un formato válido"
        assertEquals(error, Validaciones.correo("operario"))
        assertEquals(error, Validaciones.correo("operario@cloro"))
        assertEquals(error, Validaciones.correo("@cloro.cl"))
    }

    @Test
    fun correoValidoAceptaEspaciosAlrededor() {
        assertNull(Validaciones.correo("operario@cloro.cl"))
        assertNull(Validaciones.correo("  supervisor@cloro.cl  "))
    }

    // ---------- clave ----------

    @Test
    fun claveVaciaEsRechazadaYCualquierOtraSeAcepta() {
        assertEquals("Ingresa tu contraseña", Validaciones.clave(""))
        assertNull(Validaciones.clave("1234"))
    }

    // ---------- valor de cloro ----------

    @Test
    fun cloroVacioPideElValor() {
        assertEquals("Ingresa el valor medido", Validaciones.cloro(""))
        assertEquals("Ingresa el valor medido", Validaciones.cloro("  "))
    }

    @Test
    fun cloroQueNoEsNumeroMuestraEjemplo() {
        assertEquals("Escribe un número, por ejemplo 3.50", Validaciones.cloro("abc"))
    }

    @Test
    fun cloroFueraDe0a20EsRechazado() {
        val error = "El valor debe estar entre 0 y 20 mg/L"
        assertEquals(error, Validaciones.cloro("-0.1"))
        assertEquals(error, Validaciones.cloro("20.01"))
    }

    @Test
    fun cloroEnLosBordesYConComaEsValido() {
        assertNull(Validaciones.cloro("0"))
        assertNull(Validaciones.cloro("20"))
        assertNull(Validaciones.cloro("3,5"))
        assertNull(Validaciones.cloro("4.25"))
    }

    // ---------- observaciones ----------

    @Test
    fun observacionesNecesitanAlMenos3Caracteres() {
        assertEquals("Escribe al menos 3 caracteres", Validaciones.observaciones("ok"))
        assertEquals("Escribe al menos 3 caracteres", Validaciones.observaciones("  ok  "))
        assertNull(Validaciones.observaciones("Ajuste"))
    }
}
