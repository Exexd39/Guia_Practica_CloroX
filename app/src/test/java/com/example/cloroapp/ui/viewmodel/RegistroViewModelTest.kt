package com.example.cloroapp.ui.viewmodel

import com.example.cloroapp.data.network.UsuarioDto
import com.example.cloroapp.data.usuarios.CuentaRepositorio
import com.example.cloroapp.data.usuarios.RegistroRequest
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
class RegistroViewModelTest {

    private val creado = UsuarioDto("u9", "Pedro Díaz", "pedro@cloro.cl", "OPERARIO", emptyList())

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

    private fun llenarFormulario(vm: RegistroViewModel) {
        vm.onNombreChange(" Pedro Díaz ")
        vm.onCorreoChange("pedro@cloro.cl ")
        vm.onClaveChange("abcd")
        vm.onConfirmarChange("abcd")
        vm.onPreguntaChange(PREGUNTAS_SECRETAS[1])
        vm.onRespuestaChange(" Santiago ")
    }

    @Test
    fun formularioVacioMuestraUnErrorPorCampoYNoLlamaAlServidor() = runTest {
        val vm = RegistroViewModel()

        vm.registrar()

        val s = vm.estado.value
        assertNotNull(s.errorNombre)
        assertNotNull(s.errorCorreo)
        assertNotNull(s.errorClave)
        assertNotNull(s.errorPregunta)
        assertNotNull(s.errorRespuesta)
        assertFalse(s.registrado)
        coVerify(exactly = 0) { CuentaRepositorio.registrar(any()) }
    }

    @Test
    fun contrasenasDistintasNoSeEnvian() = runTest {
        val vm = RegistroViewModel()
        llenarFormulario(vm)
        vm.onConfirmarChange("otra")

        vm.registrar()

        assertEquals("Las contraseñas no coinciden", vm.estado.value.errorConfirmar)
        coVerify(exactly = 0) { CuentaRepositorio.registrar(any()) }
    }

    @Test
    fun registroCorrectoEnviaLosDatosLimpiosYMarcaRegistrado() = runTest {
        coEvery { CuentaRepositorio.registrar(any()) } returns Result.success(creado)
        val vm = RegistroViewModel()
        llenarFormulario(vm)

        vm.registrar()

        coVerify {
            CuentaRepositorio.registrar(
                RegistroRequest("Pedro Díaz", "pedro@cloro.cl", "abcd", PREGUNTAS_SECRETAS[1], "Santiago")
            )
        }
        assertTrue(vm.estado.value.registrado)
        assertFalse(vm.estado.value.cargando)
        assertNull(vm.estado.value.errorGeneral)
    }

    @Test
    fun correoRepetidoMuestraElMensajeDelServidor() = runTest {
        coEvery { CuentaRepositorio.registrar(any()) } returns
            Result.failure(Exception("El correo ya está registrado"))
        val vm = RegistroViewModel()
        llenarFormulario(vm)

        vm.registrar()

        assertEquals("El correo ya está registrado", vm.estado.value.errorGeneral)
        assertFalse(vm.estado.value.registrado)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun escribirEnUnCampoLimpiaSuError() = runTest {
        val vm = RegistroViewModel()
        vm.registrar()

        vm.onNombreChange("Ana")
        vm.onCorreoChange("ana@cloro.cl")
        vm.onClaveChange("1234")
        vm.onConfirmarChange("1234")
        vm.onPreguntaChange(PREGUNTAS_SECRETAS[0])
        vm.onRespuestaChange("Toby")

        val s = vm.estado.value
        assertNull(s.errorNombre)
        assertNull(s.errorCorreo)
        assertNull(s.errorClave)
        assertNull(s.errorConfirmar)
        assertNull(s.errorPregunta)
        assertNull(s.errorRespuesta)
    }
}
