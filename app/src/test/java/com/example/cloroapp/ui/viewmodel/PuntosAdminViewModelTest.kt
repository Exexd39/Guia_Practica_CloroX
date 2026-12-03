package com.example.cloroapp.ui.viewmodel

import com.example.cloroapp.data.puntos.PuntoDto
import com.example.cloroapp.data.puntos.PuntoRequest
import com.example.cloroapp.data.puntos.PuntosAdminRepositorio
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
class PuntosAdminViewModelTest {

    private val punto = PuntoDto("p13", "g1", "N-TQ-99", "Tanque prueba", "TANQUE", "Patio")
    private val datos = PuntoRequest("g1", "N-TQ-99", "Tanque prueba", "TANQUE", "Patio")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(PuntosAdminRepositorio)
        coEvery { PuntosAdminRepositorio.listar(any()) } returns Result.success(emptyList())
    }

    @After
    fun tearDown() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    @Test
    fun alCrearseCargaLosPuntosDeG1() = runTest {
        coEvery { PuntosAdminRepositorio.listar("g1") } returns Result.success(listOf(punto))

        val vm = PuntosAdminViewModel()

        assertEquals("g1", vm.estado.value.idGranja)
        assertEquals(listOf(punto), vm.estado.value.puntos)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun elegirGranjaCargaEsaGranja() = runTest {
        val vm = PuntosAdminViewModel()

        vm.elegirGranja("g2")

        assertEquals("g2", vm.estado.value.idGranja)
        coVerify { PuntosAdminRepositorio.listar("g2") }
    }

    @Test
    fun falloAlListarMuestraError() = runTest {
        coEvery { PuntosAdminRepositorio.listar(any()) } returns Result.failure(Exception("medicion-service caido"))

        val vm = PuntosAdminViewModel()

        assertEquals("medicion-service caido", vm.estado.value.error)
    }

    @Test
    fun crearPuntoCierraFormularioYRecarga() = runTest {
        coEvery { PuntosAdminRepositorio.crear(datos) } returns Result.success(punto)
        val vm = PuntosAdminViewModel()
        var cerrado = false

        vm.guardar(null, datos) { cerrado = true }

        assertTrue(cerrado)
        coVerify(exactly = 2) { PuntosAdminRepositorio.listar("g1") }
    }

    @Test
    fun editarPuntoLlamaActualizar() = runTest {
        coEvery { PuntosAdminRepositorio.actualizar("p13", datos) } returns Result.success(punto)
        val vm = PuntosAdminViewModel()

        vm.guardar("p13", datos) { }

        coVerify { PuntosAdminRepositorio.actualizar("p13", datos) }
        assertNull(vm.estado.value.error)
    }

    @Test
    fun codigoRepetidoMuestraErrorYNoCierra() = runTest {
        coEvery { PuntosAdminRepositorio.crear(any()) } returns
            Result.failure(Exception("Ya existe un punto con ese codigo"))
        val vm = PuntosAdminViewModel()
        var cerrado = false

        vm.guardar(null, datos) { cerrado = true }

        assertFalse(cerrado)
        assertEquals("Ya existe un punto con ese codigo", vm.estado.value.error)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun eliminarConExitoRecarga() = runTest {
        coEvery { PuntosAdminRepositorio.eliminar("p13") } returns Result.success(Unit)
        val vm = PuntosAdminViewModel()

        vm.eliminar("p13")

        coVerify(exactly = 2) { PuntosAdminRepositorio.listar("g1") }
    }

    @Test
    fun eliminarPuntoConMedicionesMuestraError() = runTest {
        coEvery { PuntosAdminRepositorio.eliminar("p1") } returns
            Result.failure(Exception("El punto tiene mediciones"))
        val vm = PuntosAdminViewModel()

        vm.eliminar("p1")

        assertEquals("El punto tiene mediciones", vm.estado.value.error)
    }
}
