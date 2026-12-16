package com.example.cloroapp.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class RangoCloroTest {

    private val rango = RangoCloro()

    // ---------- clasificar: los bordes de cada rango ----------

    @Test
    fun valoresEntre3y5SonNormales() {
        assertEquals(EstadoCloro.NORMAL, rango.clasificar(3.0))
        assertEquals(EstadoCloro.NORMAL, rango.clasificar(4.2))
        assertEquals(EstadoCloro.NORMAL, rango.clasificar(5.0))
    }

    @Test
    fun valoresEntre2yMenosDe3SonAdvertencia() {
        assertEquals(EstadoCloro.ADVERTENCIA, rango.clasificar(2.0))
        assertEquals(EstadoCloro.ADVERTENCIA, rango.clasificar(2.99))
    }

    @Test
    fun valoresSobre5HastaSeisSonAdvertencia() {
        assertEquals(EstadoCloro.ADVERTENCIA, rango.clasificar(5.01))
        assertEquals(EstadoCloro.ADVERTENCIA, rango.clasificar(6.0))
    }

    @Test
    fun valoresMenoresA2oMayoresA6SonCriticos() {
        assertEquals(EstadoCloro.CRITICO, rango.clasificar(1.99))
        assertEquals(EstadoCloro.CRITICO, rango.clasificar(0.0))
        assertEquals(EstadoCloro.CRITICO, rango.clasificar(6.01))
    }

    @Test
    fun unRangoPersonalizadoCambiaLaClasificacion() {
        val estricto = RangoCloro(minNormal = 4.0, maxNormal = 4.5, minAdvertencia = 3.5, maxAdvertencia = 5.0)
        assertEquals(EstadoCloro.ADVERTENCIA, estricto.clasificar(3.6))
        assertEquals(EstadoCloro.CRITICO, estricto.clasificar(3.0))
    }

    // ---------- desviacion ----------

    @Test
    fun enRangoNormalNoHayDesviacion() {
        assertEquals(TipoDesviacion.NINGUNA, rango.desviacion(3.0))
        assertEquals(TipoDesviacion.NINGUNA, rango.desviacion(5.0))
    }

    @Test
    fun bajoElRangoEsInsuficiente() {
        assertEquals(TipoDesviacion.INSUFICIENTE, rango.desviacion(2.99))
        assertEquals(TipoDesviacion.INSUFICIENTE, rango.desviacion(1.0))
    }

    @Test
    fun sobreElRangoEsExcesivo() {
        assertEquals(TipoDesviacion.EXCESIVO, rango.desviacion(5.01))
        assertEquals(TipoDesviacion.EXCESIVO, rango.desviacion(8.0))
    }

    // ---------- PuntoMedicion y Granja ----------

    private fun punto(id: String, cloro: Double) =
        PuntoMedicion(id, "C-$id", "Punto $id", TipoPunto.TANQUE, "Sala", cloro, "01-12-2026", "10:05")

    @Test
    fun elPuntoCalculaSuEstadoYDesviacionConSuValor() {
        val p = punto("p1", 1.5)
        assertEquals(EstadoCloro.CRITICO, p.estado)
        assertEquals(TipoDesviacion.INSUFICIENTE, p.desviacion)
        assertEquals("10:05", p.actualizado)
    }

    @Test
    fun elEstadoDeLaGranjaEsElPeorDeSusPuntos() {
        val granja = Granja("g1", "Norte", listOf(punto("p1", 4.0), punto("p2", 2.5), punto("p3", 4.5)))
        assertEquals(EstadoCloro.ADVERTENCIA, granja.estadoGeneral)

        val conCritico = granja.copy(puntos = granja.puntos + punto("p4", 7.0))
        assertEquals(EstadoCloro.CRITICO, conCritico.estadoGeneral)
    }

    @Test
    fun unaGranjaSinPuntosSeConsideraNormal() {
        assertEquals(EstadoCloro.NORMAL, Granja("g9", "Vacía", emptyList()).estadoGeneral)
    }

    @Test
    fun losTiposDePuntoYRolesTienenNombreLegible() {
        assertEquals("Línea de distribución", TipoPunto.LINEA.nombre)
        assertEquals("Supervisor", Rol.SUPERVISOR.nombre)
        assertEquals("Consulta indicadores, históricos y administra puntos", Rol.JEFATURA.descripcion)
        assertEquals("Administrador", Rol.ADMINISTRADOR.nombre)
    }

    @Test
    fun sinSesionElRolPorDefectoEsOperario() {
        SesionActual.usuario = null
        assertEquals(Rol.OPERARIO, SesionActual.rol)

        SesionActual.usuario = Usuario("u3", "Carla", "jefatura@cloro.cl", "", Rol.JEFATURA, listOf("g1"))
        assertEquals(Rol.JEFATURA, SesionActual.rol)
        SesionActual.usuario = null
    }
}
