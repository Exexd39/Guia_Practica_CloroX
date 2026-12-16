package com.example.cloroapp.ui.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacionCuentaTest {

    @Test
    fun nombreVacioOCortoEsInvalido() {
        assertEquals("Ingresa tu nombre", ValidacionCuenta.nombre("  "))
        assertEquals("El nombre debe tener al menos 3 letras", ValidacionCuenta.nombre("Al"))
        assertNull(ValidacionCuenta.nombre("Ana Pérez"))
    }

    @Test
    fun claveNuevaExigeMinimoCuatroCaracteres() {
        assertEquals("Ingresa una contraseña", ValidacionCuenta.claveNueva(""))
        assertEquals("La contraseña debe tener al menos 4 caracteres", ValidacionCuenta.claveNueva("123"))
        assertNull(ValidacionCuenta.claveNueva("1234"))
    }

    @Test
    fun claveOpcionalVaciaEsValidaPeroCortaNo() {
        assertNull(ValidacionCuenta.claveOpcional(""))
        assertEquals("La contraseña debe tener al menos 4 caracteres", ValidacionCuenta.claveOpcional("12"))
        assertNull(ValidacionCuenta.claveOpcional("abcd"))
    }

    @Test
    fun lasContrasenasDebenCoincidir() {
        assertEquals("Las contraseñas no coinciden", ValidacionCuenta.confirmar("1234", "1235"))
        assertNull(ValidacionCuenta.confirmar("1234", "1234"))
    }

    @Test
    fun preguntaYRespuestaSonObligatorias() {
        assertEquals("Elige una pregunta secreta", ValidacionCuenta.pregunta(""))
        assertNull(ValidacionCuenta.pregunta(PREGUNTAS_SECRETAS.first()))
        assertEquals("Escribe la respuesta", ValidacionCuenta.respuesta(" "))
        assertEquals("La respuesta es muy corta", ValidacionCuenta.respuesta("a"))
        assertNull(ValidacionCuenta.respuesta("Firulais"))
    }
}
