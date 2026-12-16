package com.example.cloroapp.ui.viewmodel

import com.example.cloroapp.data.model.Rol
import com.example.cloroapp.data.model.SesionActual
import com.example.cloroapp.data.model.Usuario
import com.example.cloroapp.data.usuarios.CuentaRepositorio
import com.example.cloroapp.data.usuarios.PerfilRequest
import io.mockk.coEvery
import io.mockk.coVerify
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PerfilViewModelTest {

    private val ana = Usuario("u1", "Ana Pérez", "operario@cloro.cl", "", Rol.OPERARIO, listOf("g1"))

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(CuentaRepositorio)
        SesionActual.usuario = ana
    }

    @After
    fun tearDown() {
        unmockkAll()
        SesionActual.usuario = null
        Dispatchers.resetMain()
    }

    @Test
    fun parteConLosDatosDeLaSesion() {
        val vm = PerfilViewModel()

        assertEquals("Ana Pérez", vm.estado.value.nombre)
        assertEquals("operario@cloro.cl", vm.estado.value.correo)
    }

    @Test
    fun sinSesionPartenVacios() {
        SesionActual.usuario = null

        val vm = PerfilViewModel()

        assertEquals("", vm.estado.value.nombre)
        assertEquals("", vm.estado.value.correo)
    }

    @Test
    fun sinClaveActualNoSeGuarda() = runTest {
        val vm = PerfilViewModel()

        vm.guardar()

        assertEquals("Ingresa tu contraseña", vm.estado.value.errorClaveActual)
        coVerify(exactly = 0) { CuentaRepositorio.actualizarPerfil(any()) }
    }

    @Test
    fun datosInvalidosMuestranSusErrores() = runTest {
        val vm = PerfilViewModel()
        vm.onNombreChange("A")
        vm.onCorreoChange("malo")
        vm.onClaveActualChange("1234")
        vm.onNuevaClaveChange("12")
        vm.onConfirmarChange("13")

        vm.guardar()

        val s = vm.estado.value
        assertNotNull(s.errorNombre)
        assertNotNull(s.errorCorreo)
        assertNotNull(s.errorNuevaClave)
        assertNotNull(s.errorConfirmar)
        coVerify(exactly = 0) { CuentaRepositorio.actualizarPerfil(any()) }
    }

    @Test
    fun guardarSinNuevaClaveMandaNullYLimpiaLasClaves() = runTest {
        coEvery { CuentaRepositorio.actualizarPerfil(any()) } returns Result.success(ana.copy(nombre = "Ana María"))
        val vm = PerfilViewModel()
        vm.onNombreChange("Ana María ")
        vm.onClaveActualChange("1234")

        vm.guardar()

        coVerify {
            CuentaRepositorio.actualizarPerfil(PerfilRequest("Ana María", "operario@cloro.cl", "1234", null))
        }
        val s = vm.estado.value
        assertEquals("Perfil actualizado", s.mensajeExito)
        assertEquals("", s.claveActual)
        assertNull(s.errorGeneral)
    }

    @Test
    fun guardarConNuevaClaveLaEnvia() = runTest {
        coEvery { CuentaRepositorio.actualizarPerfil(any()) } returns Result.success(ana)
        val vm = PerfilViewModel()
        vm.onClaveActualChange("1234")
        vm.onNuevaClaveChange("abcd")
        vm.onConfirmarChange("abcd")

        vm.guardar()

        coVerify {
            CuentaRepositorio.actualizarPerfil(PerfilRequest("Ana Pérez", "operario@cloro.cl", "1234", "abcd"))
        }
    }

    @Test
    fun claveActualIncorrectaMuestraElErrorDelServidor() = runTest {
        coEvery { CuentaRepositorio.actualizarPerfil(any()) } returns
            Result.failure(Exception("La contraseña actual no es correcta"))
        val vm = PerfilViewModel()
        vm.onClaveActualChange("mala")

        vm.guardar()

        assertEquals("La contraseña actual no es correcta", vm.estado.value.errorGeneral)
        assertNull(vm.estado.value.mensajeExito)
        assertEquals(false, vm.estado.value.cargando)
    }
}
