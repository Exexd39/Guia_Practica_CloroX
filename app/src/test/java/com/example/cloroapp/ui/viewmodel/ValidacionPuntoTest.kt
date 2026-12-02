package com.example.cloroapp.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacionPuntoTest {

    @Test
    fun codigoVacioEsError() {
        assertEquals("Ingresa el código", ValidacionPunto.codigo("  "))
        assertNull(ValidacionPunto.codigo("N-TQ-01"))
    }

    @Test
    fun nombreRespetaLargoDe3A60() {
        assertEquals("Ingresa el nombre", ValidacionPunto.nombre(""))
        assertEquals("El nombre debe tener al menos 3 caracteres", ValidacionPunto.nombre("ab"))
        assertEquals("El nombre no puede superar 60 caracteres", ValidacionPunto.nombre("x".repeat(61)))
        assertNull(ValidacionPunto.nombre("abc"))
        assertNull(ValidacionPunto.nombre("x".repeat(60)))
    }

    @Test
    fun tipoSoloAceptaLosTresValores() {
        assertNull(ValidacionPunto.tipo("TANQUE"))
        assertNull(ValidacionPunto.tipo("LINEA"))
        assertNull(ValidacionPunto.tipo("BEBEDERO"))
        assertEquals("Elige un tipo válido", ValidacionPunto.tipo("PISCINA"))
    }
}
