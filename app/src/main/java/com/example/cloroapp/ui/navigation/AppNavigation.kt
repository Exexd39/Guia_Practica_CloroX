package com.example.cloroapp.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.cloroapp.data.Permisos
import com.example.cloroapp.data.Repositorio
import com.example.cloroapp.data.Usuarios
import com.example.cloroapp.data.model.SesionActual
import com.example.cloroapp.ui.screen.AccionScreen
import com.example.cloroapp.ui.screen.AlertasScreen
import com.example.cloroapp.ui.screen.DashboardScreen
import com.example.cloroapp.ui.screen.DetalleGranjaScreen
import com.example.cloroapp.ui.screen.DetallePuntoScreen
import com.example.cloroapp.ui.screen.FormularioMedicionScreen
import com.example.cloroapp.ui.screen.HistorialScreen
import com.example.cloroapp.ui.screen.LoginScreen
import androidx.compose.material.icons.filled.Cloud
import com.example.cloroapp.ui.screen.ClimaScreen
import androidx.compose.material.icons.filled.Person
import com.example.cloroapp.ui.screen.UsuariosAdminScreen
import androidx.compose.material.icons.filled.Place
import com.example.cloroapp.ui.screen.PuntosAdminScreen
import com.example.cloroapp.ui.screen.PerfilScreen
import com.example.cloroapp.ui.screen.RecuperarScreen
import com.example.cloroapp.ui.screen.RegistroScreen

object Rutas {
    const val LOGIN = "login"
    const val DASHBOARD = "dashboard"
    const val ALERTAS = "alertas"
    const val HISTORIAL = "historial"
    const val DETALLE_GRANJA = "granja/{granjaId}"
    const val DETALLE_PUNTO = "punto/{puntoId}"
    const val ACCION = "accion/{puntoId}"
    const val CLIMA = "clima"
    const val USUARIOS = "usuarios"
    const val PUNTOS = "puntos"
    const val REGISTRO = "registro"
    const val RECUPERAR = "recuperar"
    const val PERFIL = "perfil"

    fun detalleGranja(id: String) = "granja/$id"
    fun detallePunto(id: String) = "punto/$id"
    fun accion(id: String) = "accion/$id"

    const val FORMULARIO = "medicion/{puntoId}"
    fun formulario(id: String) = "medicion/$id"
}

private data class PestanaInferior(
    val ruta: String,
    val texto: String,
    val icono: ImageVector
)

private val pestanas = listOf(
    PestanaInferior(Rutas.DASHBOARD, "Granjas", Icons.Default.Home),
    PestanaInferior(Rutas.ALERTAS, "Alertas", Icons.Default.Warning),
    PestanaInferior(Rutas.HISTORIAL, "Historial", Icons.AutoMirrored.Filled.List),
    PestanaInferior(Rutas.CLIMA, "Clima", Icons.Default.Cloud)
)

// Pestañas extra según el rol: jefatura administra puntos y el administrador, usuarios
private fun pestanasParaRol(): List<PestanaInferior> {
    val rol = SesionActual.rol
    val extras = mutableListOf<PestanaInferior>()
    if (Permisos.puedeAdministrarPuntos(rol)) extras += PestanaInferior(Rutas.PUNTOS, "Puntos", Icons.Default.Place)
    if (Permisos.puedeAdministrarUsuarios(rol)) extras += PestanaInferior(Rutas.USUARIOS, "Usuarios", Icons.Default.Person)
    return pestanas + extras
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route
    val todas by Repositorio.granjas.collectAsState()
    val visibles = pestanasParaRol()

    Scaffold(
        bottomBar = {
            if (visibles.any { it.ruta == rutaActual }) {
                NavigationBar {
                    visibles.forEach { pestana ->
                        NavigationBarItem(
                            selected = rutaActual == pestana.ruta,
                            onClick = {
                                navController.navigate(pestana.ruta) {
                                    popUpTo(Rutas.DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(pestana.icono, contentDescription = pestana.texto) },
                            label = { Text(pestana.texto) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Rutas.LOGIN,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { slideInHorizontally(initialOffsetX = { it / 4 }) + fadeIn(tween(250)) },
            exitTransition = { fadeOut(tween(150)) },
            popEnterTransition = { fadeIn(tween(250)) },
            popExitTransition = { slideOutHorizontally(targetOffsetX = { it / 4 }) + fadeOut(tween(200)) }
        ) {

            composable(Rutas.LOGIN) {
                LoginScreen(
                    onIngresar = { usuario ->
                        SesionActual.usuario = usuario
                        navController.navigate(Rutas.DASHBOARD) {
                            popUpTo(Rutas.LOGIN) { inclusive = true }
                        }
                    },
                    onRegistrarse = { navController.navigate(Rutas.REGISTRO) },
                    onRecuperar = { navController.navigate(Rutas.RECUPERAR) }
                )
            }

            composable(Rutas.REGISTRO) {
                RegistroScreen(onVolver = { navController.popBackStack() })
            }

            composable(Rutas.RECUPERAR) {
                RecuperarScreen(onVolver = { navController.popBackStack() })
            }

            composable(Rutas.PERFIL) {
                PerfilScreen(onVolver = { navController.popBackStack() })
            }

            composable(Rutas.DASHBOARD) {
                DashboardScreen(
                    onGranjaClick = { granja ->
                        navController.navigate(Rutas.detalleGranja(granja.id))
                    },
                    onSalir = {
                        navController.navigate(Rutas.LOGIN) {
                            popUpTo(navController.graph.id) { inclusive = true }
                        }
                    },
                    onPerfil = { navController.navigate(Rutas.PERFIL) }
                )
            }

            composable(Rutas.ALERTAS) {
                AlertasScreen(
                    granjas = Usuarios.granjasVisibles(SesionActual.usuario, todas),
                    rol = SesionActual.rol,
                    onRegistrarClick = { punto ->
                        navController.navigate(Rutas.accion(punto.id))
                    }
                )
            }

            composable(Rutas.HISTORIAL) {
                HistorialScreen(
                    granjas = Usuarios.granjasVisibles(SesionActual.usuario, todas),
                    onPuntoClick = { punto ->
                        navController.navigate(Rutas.detallePunto(punto.id))
                    }
                )
            }

            composable(Rutas.DETALLE_GRANJA) { entrada ->
                val granjaId = entrada.arguments?.getString("granjaId")
                val granja = Usuarios.granjasVisibles(SesionActual.usuario, todas)
                    .find { it.id == granjaId }
                if (granja != null) {
                    DetalleGranjaScreen(
                        granja = granja,
                        onVolver = { navController.popBackStack() },
                        onPuntoClick = { punto ->
                            navController.navigate(Rutas.detallePunto(punto.id))
                        }
                    )
                }
            }

            composable(Rutas.DETALLE_PUNTO) { entrada ->
                val puntoId = entrada.arguments?.getString("puntoId")
                val encontrado = puntoId?.let { Repositorio.buscarPunto(it, todas) }
                if (encontrado != null) {
                    DetallePuntoScreen(
                        granja = encontrado.first,
                        punto = encontrado.second,
                        onVolver = { navController.popBackStack() },
                        puedeRegistrarMedicion = Permisos.puedeRegistrarMedicion(SesionActual.rol),
                        onRegistrarMedicion = {
                            navController.navigate(Rutas.formulario(encontrado.second.id))
                        }
                    )
                }
            }

            composable(Rutas.ACCION) { entrada ->
                val puntoId = entrada.arguments?.getString("puntoId")
                val encontrado = puntoId?.let { Repositorio.buscarPunto(it, todas) }
                if (encontrado != null) {
                    AccionScreen(
                        granja = encontrado.first,
                        punto = encontrado.second,
                        onVolver = { navController.popBackStack() }
                    )
                }
            }

            composable(Rutas.FORMULARIO) { entrada ->
                val puntoId = entrada.arguments?.getString("puntoId")
                val encontrado = puntoId?.let { Repositorio.buscarPunto(it, todas) }
                if (encontrado != null) {
                    FormularioMedicionScreen(
                        granja = encontrado.first,
                        punto = encontrado.second,
                        onVolver = { navController.popBackStack() }
                    )
                }
            }
            composable(Rutas.CLIMA) {
                ClimaScreen(granjas = Usuarios.granjasVisibles(SesionActual.usuario, todas))
            }
            composable(Rutas.PUNTOS) {
                PuntosAdminScreen(onVolver = { navController.popBackStack() })
            }
            composable(Rutas.USUARIOS) {
                UsuariosAdminScreen(onVolver = { navController.popBackStack() })
            }
        }
    }
}