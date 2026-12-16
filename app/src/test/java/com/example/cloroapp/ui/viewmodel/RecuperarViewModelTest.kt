package com.example.cloroapp.ui.viewmodel

import com.example.cloroapp.data.usuarios.CuentaRepositorio
import com.example.cloroapp.data.usuarios.RecuperarRequest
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecuperarViewModelTest {

    private val pregunta = "¿Cómo se llamaba tu primera mascota?"

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(CuentaRepositorio)
    }

    @After
    fun tearDown() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    // Deja el ViewModel en el paso 2 (con la pregunta ya cargada)
    private fun enPaso2(): RecuperarViewModel {
        coEvery { CuentaRepositorio.buscarPregunta("operario@cloro.cl") } returns Result.success(pregunta)
        val vm = RecuperarViewModel()
        vm.onCorreoChange("operario@cloro.cl")
        vm.buscarPregunta()
        return vm
    }

    @Test
    fun correoInvalidoNoBuscaLaPregunta() = runTest {
        val vm = RecuperarViewModel()
        vm.onCorreoChange("no-es-correo")

        vm.buscarPregunta()

        assertEquals("El correo no tiene un formato válido", vm.estado.value.errorCorreo)
        coVerify(exactly = 0) { CuentaRepositorio.buscarPregunta(any()) }
    }

    @Test
    fun correoCorrectoMuestraLaPregunta() = runTest {
        val vm = enPaso2()

        assertEquals(pregunta, vm.estado.value.pregunta)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun correoQueNoExisteMuestraElError() = runTest {
        coEvery { CuentaRepositorio.buscarPregunta(any()) } returns
            Result.failure(Exception("No existe una cuenta con ese correo"))
        val vm = RecuperarViewModel()
        vm.onCorreoChange("nadie@cloro.cl")

        vm.buscarPregunta()

        assertNull(vm.estado.value.pregunta)
        assertEquals("No existe una cuenta con ese correo", vm.estado.value.errorGeneral)
    }

    @Test
    fun cambiarElCorreoVuelveAlPaso1() = runTest {
        val vm = enPaso2()

        vm.onCorreoChange("otro@cloro.cl")

        assertNull(vm.estado.value.pregunta)
    }

    @Test
    fun cambiarClaveSinPreguntaNoHaceNada() = runTest {
        val vm = RecuperarViewModel()

        vm.cambiarClave()

        coVerify(exactly = 0) { CuentaRepositorio.recuperar(any()) }
    }

    @Test
    fun paso2ValidaRespuestaYContrasenas() = runTest {
        val vm = enPaso2()
        vm.onClaveChange("12")
        vm.onConfirmarChange("13")

        vm.cambiarClave()

        val s = vm.estado.value
        assertNotNull(s.errorRespuesta)
        assertNotNull(s.errorClave)
        assertNotNull(s.errorConfirmar)
        coVerify(exactly = 0) { CuentaRepositorio.recuperar(any()) }
    }

    @Test
    fun respuestaCorrectaCambiaLaClave() = runTest {
        coEvery { CuentaRepositorio.recuperar(any()) } returns Result.success(Unit)
        val vm = enPaso2()
        vm.onRespuestaChange(" Firulais ")
        vm.onClaveChange("nueva1")
        vm.onConfirmarChange("nueva1")

        vm.cambiarClave()

        coVerify { CuentaRepositorio.recuperar(RecuperarRequest("operario@cloro.cl", "Firulais", "nueva1")) }
        assertTrue(vm.estado.value.recuperada)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun respuestaIncorrectaMuestraElError() = runTest {
        coEvery { CuentaRepositorio.recuperar(any()) } returns
            Result.failure(Exception("La respuesta no es correcta"))
        val vm = enPaso2()
        vm.onRespuestaChange("Michi")
        vm.onClaveChange("nueva1")
        vm.onConfirmarChange("nueva1")

        vm.cambiarClave()

        assertEquals("La respuesta no es correcta", vm.estado.value.errorGeneral)
        assertFalse(vm.estado.value.recuperada)
    }
}
