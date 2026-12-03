package com.example.cloroapp.ui.viewmodel

import android.content.Context
import com.example.cloroapp.data.Repositorio
import com.example.cloroapp.data.model.Granja
import com.example.cloroapp.data.model.Rol
import com.example.cloroapp.data.model.SesionActual
import com.example.cloroapp.data.model.Usuario
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.runs
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val g1 = Granja("g1", "Granja Norte", emptyList())
    private val g2 = Granja("g2", "Granja Sur", emptyList())

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(Repositorio)
        every { Repositorio.granjas } returns MutableStateFlow(listOf(g1, g2))
    }

    @After
    fun tearDown() {
        SesionActual.usuario = null
        unmockkAll()
        Dispatchers.resetMain()
    }

    @Test
    fun operarioSoloVeSusGranjas() = runTest {
        SesionActual.usuario = Usuario("u1", "Op", "operario@cloro.cl", "", Rol.OPERARIO, listOf("g1"))
        val vm = DashboardViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.granjas.collect {} }

        assertEquals(listOf(g1), vm.granjas.value)
    }

    @Test
    fun cargarPideGranjasYRevisaAlertas() = runTest {
        val contexto = mockk<Context>(relaxed = true)
        coEvery { Repositorio.cargarGranjas() } returns Result.success(Unit)
        coEvery { Repositorio.revisarAlertasCriticas(contexto) } just runs
        val vm = DashboardViewModel()

        vm.cargar(contexto)

        coVerify { Repositorio.cargarGranjas() }
        coVerify { Repositorio.revisarAlertasCriticas(contexto) }
    }

    @Test
    fun reintentarVuelveACargarGranjas() = runTest {
        coEvery { Repositorio.cargarGranjas() } returns Result.success(Unit)
        val vm = DashboardViewModel()

        vm.reintentar()

        coVerify(exactly = 1) { Repositorio.cargarGranjas() }
    }

    @Test
    fun cerrarSesionBorraElUsuario() {
        every { Repositorio.cerrarSesion() } just runs
        SesionActual.usuario = Usuario("u3", "Jefa", "jefatura@cloro.cl", "", Rol.JEFATURA, emptyList())
        val vm = DashboardViewModel()

        vm.cerrarSesion()

        assertNull(SesionActual.usuario)
        verify { Repositorio.cerrarSesion() }
    }
}
