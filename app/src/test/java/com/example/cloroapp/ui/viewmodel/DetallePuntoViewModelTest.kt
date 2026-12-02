package com.example.cloroapp.ui.viewmodel

import com.example.cloroapp.data.Repositorio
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetallePuntoViewModelTest {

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
    fun estadoInicialEsPeriodo24hCargando() {
        val estado = DetallePuntoViewModel().estado.value
        assertEquals("24h", estado.periodo)
        assertTrue(estado.cargando)
        assertTrue(estado.historial.isEmpty())
    }

    @Test
    fun cargarConExitoCalculaEstadisticas() = runTest {
        coEvery { Repositorio.cargarHistorial("p1", "24h") } returns Result.success(listOf(2.0, 4.0, 6.0))
        val vm = DetallePuntoViewModel()

        vm.cargar("p1")

        val estado = vm.estado.value
        assertFalse(estado.cargando)
        assertNull(estado.error)
        assertEquals(4.0, estado.promedio, 0.001)
        assertEquals(6.0, estado.maximo, 0.001)
        assertEquals(2.0, estado.minimo, 0.001)
    }

    @Test
    fun falloDelRepositorioDejaHistorialVacioYError() = runTest {
        coEvery { Repositorio.cargarHistorial(any(), any()) } returns Result.failure(Exception("Error 500"))
        val vm = DetallePuntoViewModel()

        vm.cargar("p1")

        val estado = vm.estado.value
        assertEquals("Error 500", estado.error)
        assertTrue(estado.historial.isEmpty())
        assertEquals(0.0, estado.maximo, 0.001)
        assertEquals(0.0, estado.minimo, 0.001)
        assertFalse(estado.cargando)
    }

    @Test
    fun cambiarPeriodoRecargaConElNuevoPeriodo() = runTest {
        coEvery { Repositorio.cargarHistorial("p1", "7d") } returns Result.success(listOf(3.0))
        val vm = DetallePuntoViewModel()

        vm.cambiarPeriodo("p1", "7d")

        assertEquals("7d", vm.estado.value.periodo)
        assertEquals(listOf(3.0), vm.estado.value.historial)
        coVerify { Repositorio.cargarHistorial("p1", "7d") }
    }
}
