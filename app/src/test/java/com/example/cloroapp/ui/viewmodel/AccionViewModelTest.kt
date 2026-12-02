package com.example.cloroapp.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.cloroapp.data.Evidencias
import com.example.cloroapp.data.Repositorio
import com.example.cloroapp.data.model.RegistroAccion
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.verify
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
import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AccionViewModelTest {

    private val contexto = mockk<Context>(relaxed = true)
    private val accion = RegistroAccion("p1", "Limpieza de red", "Se limpio", "2026-12-01", "SUPERVISOR")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkObject(Repositorio)
        mockkObject(Evidencias)
    }

    @After
    fun tearDown() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    // Las funciones de evidencia usan Dispatchers.IO (otro hilo): esperamos a que el estado cambie
    private fun esperar(condicion: () -> Boolean) {
        val limite = System.currentTimeMillis() + 3_000
        while (!condicion() && System.currentTimeMillis() < limite) Thread.sleep(10)
        assertTrue("La condicion no se cumplio a tiempo", condicion())
    }

    @Test
    fun estadoInicialUsaElPrimerTipo() {
        val estado = AccionViewModel().estado.value
        assertEquals(TIPOS_ACCION.first(), estado.tipo)
        assertEquals("", estado.observaciones)
        assertFalse(estado.guardado)
        assertTrue(estado.historial.isEmpty())
    }

    @Test
    fun cambiarTipoYObservacionesActualizaEstado() {
        val vm = AccionViewModel()

        vm.onTipoChange("Otra")
        vm.onObservacionesChange("Texto")

        assertEquals("Otra", vm.estado.value.tipo)
        assertEquals("Texto", vm.estado.value.observaciones)
        assertNull(vm.estado.value.errorObservaciones)
    }

    @Test
    fun observacionesCortasMuestranErrorYNoGuardan() = runTest {
        val vm = AccionViewModel()
        vm.onObservacionesChange("ab")

        vm.guardar("p1")

        assertEquals("Escribe al menos 3 caracteres", vm.estado.value.errorObservaciones)
        assertFalse(vm.estado.value.guardado)
        coVerify(exactly = 0) { Repositorio.registrarAccion(any(), any(), any()) }
    }

    @Test
    fun guardarConExitoLimpiaYRecargaHistorial() = runTest {
        coEvery { Repositorio.registrarAccion("p1", "Otra", "Se reviso todo") } returns Result.success(Unit)
        coEvery { Repositorio.cargarAcciones("p1") } returns Result.success(listOf(accion))
        val vm = AccionViewModel()
        vm.onTipoChange("Otra")
        vm.onObservacionesChange("  Se reviso todo  ")

        vm.guardar("p1")

        val estado = vm.estado.value
        assertTrue(estado.guardado)
        assertEquals("", estado.observaciones)
        assertEquals(listOf(accion), estado.historial)
        assertFalse(estado.enviando)
    }

    @Test
    fun falloAlGuardarMuestraErrorGeneral() = runTest {
        coEvery { Repositorio.registrarAccion(any(), any(), any()) } returns
            Result.failure(Exception("No hay sesion iniciada"))
        val vm = AccionViewModel()
        vm.onObservacionesChange("Ajuste de bomba")

        vm.guardar("p1")

        assertEquals("No hay sesion iniciada", vm.estado.value.errorGeneral)
        assertFalse(vm.estado.value.guardado)
        assertFalse(vm.estado.value.enviando)
    }

    @Test
    fun cargarHistorialConFalloNoCambiaLaLista() = runTest {
        coEvery { Repositorio.cargarAcciones("p1") } returns Result.failure(Exception("x"))
        val vm = AccionViewModel()

        vm.cargarHistorial("p1")

        assertTrue(vm.estado.value.historial.isEmpty())
    }

    @Test
    fun cargarEvidenciasLlenaLaLista() {
        val archivos = listOf(File("a.jpg"), File("b.jpg"))
        every { Evidencias.listar(contexto, "p1") } returns archivos
        val vm = AccionViewModel()

        vm.cargarEvidencias(contexto, "p1")

        esperar { vm.estado.value.evidencias == archivos }
    }

    @Test
    fun guardarEvidenciaMuestraMensajeDeExito() {
        val bitmap = mockk<Bitmap>()
        every { Evidencias.guardar(contexto, "p1", bitmap) } returns File("a.jpg")
        every { Evidencias.listar(contexto, "p1") } returns listOf(File("a.jpg"))
        val vm = AccionViewModel()

        vm.guardarEvidencia(contexto, "p1", bitmap)

        esperar { vm.estado.value.evidencias.size == 1 }
        assertTrue(vm.estado.value.mensajeEvidencia!!.contains("Foto guardada"))
    }

    @Test
    fun guardarEvidenciaConErrorMuestraMensaje() {
        val bitmap = mockk<Bitmap>()
        every { Evidencias.guardar(any(), any(), any()) } throws IOException("disco lleno")
        every { Evidencias.listar(any(), any()) } returns emptyList()
        val vm = AccionViewModel()

        vm.guardarEvidencia(contexto, "p1", bitmap)

        esperar { vm.estado.value.mensajeEvidencia == "No se pudo guardar la foto" }
    }

    @Test
    fun imagenIlegibleDesdeUriMuestraMensaje() {
        val uri = mockk<Uri>()
        every { Evidencias.desdeUri(contexto, uri, any()) } returns null
        val vm = AccionViewModel()

        vm.guardarEvidenciaDesdeUri(contexto, "p1", uri)

        esperar { vm.estado.value.mensajeEvidencia == "No se pudo leer la imagen seleccionada" }
    }

    @Test
    fun imagenValidaDesdeUriSeGuarda() {
        val uri = mockk<Uri>()
        val bitmap = mockk<Bitmap>()
        every { Evidencias.desdeUri(contexto, uri, any()) } returns bitmap
        every { Evidencias.guardar(contexto, "p1", bitmap) } returns File("c.jpg")
        every { Evidencias.listar(contexto, "p1") } returns listOf(File("c.jpg"))
        val vm = AccionViewModel()

        vm.guardarEvidenciaDesdeUri(contexto, "p1", uri)

        esperar { vm.estado.value.evidencias.isNotEmpty() }
        verify { Evidencias.guardar(contexto, "p1", bitmap) }
    }

    @Test
    fun eliminarEvidenciaRecargaLaLista() {
        val archivo = File("a.jpg")
        every { Evidencias.eliminar(archivo) } returns true
        every { Evidencias.listar(contexto, "p1") } returns listOf(File("otra.jpg"))
        val vm = AccionViewModel()

        vm.eliminarEvidencia(contexto, "p1", archivo)

        esperar { vm.estado.value.evidencias.size == 1 }
        verify { Evidencias.eliminar(archivo) }
    }

    @Test
    fun avisarEvidenciaGuardaElMensaje() {
        val vm = AccionViewModel()

        vm.avisarEvidencia("Permiso de camara denegado")

        assertEquals("Permiso de camara denegado", vm.estado.value.mensajeEvidencia)
    }
}
