package com.example.cloroapp.ui.viewmodel

import com.example.cloroapp.data.Repositorio
import com.example.cloroapp.data.ResultadoEnvio
import com.example.cloroapp.data.model.EstadoCloro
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MedicionViewModelTest {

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
    fun estadoInicialEstaVacio() {
        val estado = MedicionViewModel().estado.value
        assertEquals("", estado.texto)
        assertNull(estado.error)
        assertNull(estado.resultado)
        assertFalse(estado.enviando)
    }

    @Test
    fun valorVacioMuestraErrorYNoLlamaAlRepositorio() = runTest {
        val vm = MedicionViewModel()

        vm.guardar("p1")

        assertEquals("Ingresa el valor medido", vm.estado.value.error)
        coVerify(exactly = 0) { Repositorio.registrarMedicion(any(), any()) }
    }

    @Test
    fun valorFueraDeRangoMuestraError() {
        val vm = MedicionViewModel()
        vm.onTextoChange("25")

        vm.guardar("p1")

        assertEquals("El valor debe estar entre 0 y 20 mg/L", vm.estado.value.error)
    }

    @Test
    fun registrarValorValidoGuardaResultadoYLimpiaTexto() = runTest {
        val esperado = ResultadoEnvio(EstadoCloro.NORMAL, hayAlerta = false)
        coEvery { Repositorio.registrarMedicion("p1", 4.0) } returns Result.success(esperado)
        val vm = MedicionViewModel()
        vm.onTextoChange("4,0")

        vm.guardar("p1")

        val estado = vm.estado.value
        assertEquals(esperado, estado.resultado)
        assertEquals("", estado.texto)
        assertNull(estado.error)
        assertFalse(estado.enviando)
    }

    @Test
    fun falloDelRepositorioMuestraMensaje() = runTest {
        coEvery { Repositorio.registrarMedicion(any(), any()) } returns
            Result.failure(Exception("Sin conexion"))
        val vm = MedicionViewModel()
        vm.onTextoChange("3.5")

        vm.guardar("p1")

        assertEquals("Sin conexion", vm.estado.value.error)
        assertEquals("3.5", vm.estado.value.texto)
        assertFalse(vm.estado.value.enviando)
    }

    @Test
    fun escribirLimpiaErrorYResultado() = runTest {
        coEvery { Repositorio.registrarMedicion(any(), any()) } returns
            Result.success(ResultadoEnvio(EstadoCloro.CRITICO, hayAlerta = true))
        val vm = MedicionViewModel()
        vm.onTextoChange("1")
        vm.guardar("p1")
        assertNotNull(vm.estado.value.resultado)

        vm.onTextoChange("2")

        assertNull(vm.estado.value.resultado)
        assertNull(vm.estado.value.error)
    }
}
