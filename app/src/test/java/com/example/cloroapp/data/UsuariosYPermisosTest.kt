package com.example.cloroapp.data

import com.example.cloroapp.data.model.Granja
import com.example.cloroapp.data.model.Rol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsuariosYPermisosTest {

    // ---------- Usuarios locales (respaldo sin conexión) ----------

    @Test
    fun autenticaConCorreoSinImportarMayusculasNiEspacios() {
        val u = Usuarios.autenticar("  Supervisor@Cloro.CL ", "1234")
        assertNotNull(u)
        assertEquals("u2", u!!.id)
        assertEquals(Rol.SUPERVISOR, u.rol)
    }

    @Test
    fun claveIncorrectaOCorreoDesconocidoNoAutentican() {
        assertNull(Usuarios.autenticar("supervisor@cloro.cl", "9999"))
        assertNull(Usuarios.autenticar("nadie@cloro.cl", "1234"))
    }

    @Test
    fun cadaUsuarioVeSoloSusGranjas() {
        val todas = listOf(Granja("g1", "Norte", emptyList()), Granja("g2", "Sur", emptyList()), Granja("g3", "Melipilla", emptyList()))
        val operario = Usuarios.lista.first { it.rol == Rol.OPERARIO }
        val jefatura = Usuarios.lista.first { it.rol == Rol.JEFATURA }

        assertEquals(listOf("g1"), Usuarios.granjasVisibles(operario, todas).map { it.id })
        assertEquals(3, Usuarios.granjasVisibles(jefatura, todas).size)
    }

    @Test
    fun sinSesionNoSeVeNingunaGranja() {
        assertTrue(Usuarios.granjasVisibles(null, listOf(Granja("g1", "Norte", emptyList()))).isEmpty())
    }

    // ---------- Permisos por rol ----------

    @Test
    fun jefaturaSoloConsulta() {
        assertFalse(Permisos.puedeRegistrarMedicion(Rol.JEFATURA))
        assertFalse(Permisos.puedeRegistrarAccion(Rol.JEFATURA))
        assertFalse(Permisos.puedeCerrarAlerta(Rol.JEFATURA))
    }

    @Test
    fun operarioRegistraPeroNoCierraAlertas() {
        assertTrue(Permisos.puedeRegistrarMedicion(Rol.OPERARIO))
        assertTrue(Permisos.puedeRegistrarAccion(Rol.OPERARIO))
        assertFalse(Permisos.puedeCerrarAlerta(Rol.OPERARIO))
    }

    @Test
    fun soloElSupervisorCierraAlertas() {
        assertTrue(Permisos.puedeCerrarAlerta(Rol.SUPERVISOR))
        assertTrue(Permisos.puedeRegistrarMedicion(Rol.SUPERVISOR))
    }

    @Test
    fun administradorSoloGestionaUsuarios() {
        assertTrue(Permisos.puedeAdministrarUsuarios(Rol.ADMINISTRADOR))
        assertFalse(Permisos.puedeAdministrarPuntos(Rol.ADMINISTRADOR))
        assertFalse(Permisos.puedeRegistrarMedicion(Rol.ADMINISTRADOR))
        assertFalse(Permisos.puedeRegistrarAccion(Rol.ADMINISTRADOR))
        assertFalse(Permisos.puedeCerrarAlerta(Rol.ADMINISTRADOR))
    }

    @Test
    fun soloJefaturaAdministraPuntos() {
        assertTrue(Permisos.puedeAdministrarPuntos(Rol.JEFATURA))
        assertFalse(Permisos.puedeAdministrarUsuarios(Rol.JEFATURA))
        assertFalse(Permisos.puedeAdministrarPuntos(Rol.OPERARIO))
        assertFalse(Permisos.puedeAdministrarUsuarios(Rol.SUPERVISOR))
    }

    @Test
    fun hayCuatroRolesYElAdministradorExisteSinConexion() {
        assertEquals(4, Rol.entries.size)
        val admin = Usuarios.autenticar("admin@cloro.cl", "1234")
        assertEquals(Rol.ADMINISTRADOR, admin?.rol)
    }
}
