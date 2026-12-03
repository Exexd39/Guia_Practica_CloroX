package com.example.cloroapp.ui.viewmodel

import com.example.cloroapp.data.PreferenciasEnMemoria
import com.example.cloroapp.data.network.ServidorConfig
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LoginServidorTest {

    private lateinit var vm: LoginViewModel

    @Before
    fun setUp() {
        ServidorConfig.configurar(PreferenciasEnMemoria())
        vm = LoginViewModel()
    }

    @After
    fun tearDown() {
        ServidorConfig.cambiar(ServidorConfig.POR_DEFECTO)
    }

    @Test
    fun abrirYCerrarElCampoDelServidor() {
        vm.alternarServidor()
        assertTrue(vm.estado.value.editandoServidor)
        assertEquals("127.0.0.1", vm.estado.value.servidor)

        vm.alternarServidor()
        assertFalse(vm.estado.value.editandoServidor)
    }

    @Test
    fun guardarUnaIpValidaCambiaElServidor() {
        vm.alternarServidor()
        vm.onServidorChange(" 192.168.1.20 ")

        vm.guardarServidor()

        assertEquals("192.168.1.20", ServidorConfig.host)
        assertEquals("192.168.1.20", vm.estado.value.servidor)
        assertFalse(vm.estado.value.editandoServidor)
    }

    @Test
    fun unaDireccionInvalidaMuestraErrorYNoSeGuarda() {
        vm.alternarServidor()
        vm.onServidorChange("")

        vm.guardarServidor()

        assertEquals("Escribe la IP de la PC, por ejemplo 192.168.1.20", vm.estado.value.errorServidor)
        assertEquals("127.0.0.1", ServidorConfig.host)
        assertTrue(vm.estado.value.editandoServidor)

        vm.onServidorChange("1")
        assertNull(vm.estado.value.errorServidor)   // escribir limpia el error
    }

    @Test
    fun usarEmuladorVuelveA127() {
        ServidorConfig.cambiar("10.31.90.129")

        vm.usarEmulador()

        assertEquals("127.0.0.1", ServidorConfig.host)
        assertEquals("127.0.0.1", vm.estado.value.servidor)
    }
}
