package com.example.cloroapp.ui.viewmodel

import com.example.cloroapp.data.network.UsuarioDto
import com.example.cloroapp.data.usuarios.UsuarioRequest
import com.example.cloroapp.data.usuarios.UsuariosAdminRepositorio
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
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
class UsuariosAdminViewModelTest {

    private val usuario = mockk<UsuarioDto>(relaxed = true)
    private val datos = UsuarioRequest("Ana", "ana@cloro.cl", "1234", "OPERARIO", listOf("g1"))

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(UsuariosAdminRepositorio)
    }

    @After
    fun tearDown() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    @Test
    fun alCrearseCargaLaLista() = runTest {
        coEvery { UsuariosAdminRepositorio.listar() } returns Result.success(listOf(usuario))

        val vm = UsuariosAdminViewModel()

        assertEquals(listOf(usuario), vm.estado.value.usuarios)
        assertFalse(vm.estado.value.cargando)
        assertNull(vm.estado.value.error)
    }

    @Test
    fun falloAlListarMuestraError() = runTest {
        coEvery { UsuariosAdminRepositorio.listar() } returns Result.failure(Exception("caido"))

        val vm = UsuariosAdminViewModel()

        assertEquals("caido", vm.estado.value.error)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun guardarSinIdCreaYRecarga() = runTest {
        coEvery { UsuariosAdminRepositorio.listar() } returns Result.success(emptyList())
        coEvery { UsuariosAdminRepositorio.crear(datos) } returns Result.success(usuario)
        val vm = UsuariosAdminViewModel()
        var cerrado = false

        vm.guardar(null, datos) { cerrado = true }

        assertTrue(cerrado)
        coVerify { UsuariosAdminRepositorio.crear(datos) }
        coVerify(exactly = 2) { UsuariosAdminRepositorio.listar() }
    }

    @Test
    fun guardarConIdActualiza() = runTest {
        coEvery { UsuariosAdminRepositorio.listar() } returns Result.success(emptyList())
        coEvery { UsuariosAdminRepositorio.actualizar("u9", datos) } returns Result.success(usuario)
        val vm = UsuariosAdminViewModel()

        vm.guardar("u9", datos) { }

        coVerify { UsuariosAdminRepositorio.actualizar("u9", datos) }
    }

    @Test
    fun falloAlGuardarMuestraErrorYNoCierra() = runTest {
        coEvery { UsuariosAdminRepositorio.listar() } returns Result.success(emptyList())
        coEvery { UsuariosAdminRepositorio.crear(any()) } returns Result.failure(Exception("Correo repetido"))
        val vm = UsuariosAdminViewModel()
        var cerrado = false

        vm.guardar(null, datos) { cerrado = true }

        assertFalse(cerrado)
        assertEquals("Correo repetido", vm.estado.value.error)
        assertFalse(vm.estado.value.cargando)
    }

    @Test
    fun eliminarConExitoRecarga() = runTest {
        coEvery { UsuariosAdminRepositorio.listar() } returns Result.success(emptyList())
        coEvery { UsuariosAdminRepositorio.eliminar("u9") } returns Result.success(Unit)
        val vm = UsuariosAdminViewModel()

        vm.eliminar("u9")

        coVerify(exactly = 2) { UsuariosAdminRepositorio.listar() }
    }

    @Test
    fun falloAlEliminarMuestraError() = runTest {
        coEvery { UsuariosAdminRepositorio.listar() } returns Result.success(emptyList())
        coEvery { UsuariosAdminRepositorio.eliminar(any()) } returns Result.failure(Exception("Sin permiso"))
        val vm = UsuariosAdminViewModel()

        vm.eliminar("u9")

        assertEquals("Sin permiso", vm.estado.value.error)
    }
}
