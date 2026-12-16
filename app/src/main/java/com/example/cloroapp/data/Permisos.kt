package com.example.cloroapp.data

import com.example.cloroapp.data.model.Rol

// Reglas del caso: el operario registra, el supervisor cierra,
// jefatura consulta y administra puntos, y el administrador gestiona usuarios.
object Permisos {
    // Jefatura y administrador no trabajan en terreno: solo consultan
    private fun soloConsulta(rol: Rol): Boolean = rol == Rol.JEFATURA || rol == Rol.ADMINISTRADOR

    fun puedeRegistrarAccion(rol: Rol): Boolean = !soloConsulta(rol)
    fun puedeCerrarAlerta(rol: Rol): Boolean = rol == Rol.SUPERVISOR
    fun puedeRegistrarMedicion(rol: Rol): Boolean = !soloConsulta(rol)
    fun puedeAdministrarPuntos(rol: Rol): Boolean = rol == Rol.JEFATURA
    fun puedeAdministrarUsuarios(rol: Rol): Boolean = rol == Rol.ADMINISTRADOR
}