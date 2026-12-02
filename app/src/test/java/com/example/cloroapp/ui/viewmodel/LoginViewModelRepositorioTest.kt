package com.example.cloroapp.ui.viewmodel

import com.example.cloroapp.data.Repositorio
import com.example.cloroapp.data.model.Rol
import com.example.cloroapp.data.model.Usuario
import io.mockk.coEvery
import io.mockk.mockkObject
import io.mockk.unmockkAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

// Casos de login que llegan al repositorio (simulado con MockK)
@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelRepositorioTest {

    private val operario = Usuario("u1", "Operario", "operario@cloro.cl", "", Rol.OPERARIO, listOf("g1"))

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(Repositorio)
    }

    @After
    fun tearDown() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    @Test
    fun loginCorrectoEntregaElUsuario() = runTest {
        coEvery { Repositorio.login("operario@cloro.cl", "1234") } returns Result.success(operario)
        val vm = LoginViewModel()
        vm.onCorreoChange("operario@cloro.cl")
        vm.onClaveChange("1234")
        var recibido: Usuario? = null

        vm.ingresar { recibido = it }

        assertEquals(operario, recibido)
        assertNull(vm.estado.value.errorGeneral)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun loginFallidoMuestraMensajeDelServidor() = runTest {
        coEvery { Repositorio.login(any(), any()) } returns
            Result.failure(Exception("Correo o contraseña incorrectos"))
        val vm = LoginViewModel()
        vm.onCorreoChange("operario@cloro.cl")
        vm.onClaveChange("mala")
        var recibido: Usuario? = null

        vm.ingresar { recibido = it }

        assertNull(recibido)
        assertEquals("Correo o contraseña incorrectos", vm.estado.value.errorGeneral)
        assertFalse(vm.estado.value.cargando)
    }
}
