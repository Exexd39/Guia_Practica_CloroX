package com.example.cloroapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloroapp.data.model.SesionActual
import com.example.cloroapp.data.usuarios.CuentaRepositorio
import com.example.cloroapp.data.usuarios.PerfilRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PerfilUiState(
    val nombre: String = "",
    val correo: String = "",
    val claveActual: String = "",
    val nuevaClave: String = "",
    val confirmar: String = "",
    val errorNombre: String? = null,
    val errorCorreo: String? = null,
    val errorClaveActual: String? = null,
    val errorNuevaClave: String? = null,
    val errorConfirmar: String? = null,
    val errorGeneral: String? = null,
    val mensajeExito: String? = null,
    val cargando: Boolean = false
)

class PerfilViewModel : ViewModel() {
    // Parte con los datos de quien inició sesión
    private val _estado = MutableStateFlow(
        PerfilUiState(
            nombre = SesionActual.usuario?.nombre.orEmpty(),
            correo = SesionActual.usuario?.correo.orEmpty()
        )
    )
    val estado: StateFlow<PerfilUiState> = _estado

    fun onNombreChange(v: String) = _estado.update { it.copy(nombre = v, errorNombre = null, mensajeExito = null) }
    fun onCorreoChange(v: String) = _estado.update { it.copy(correo = v, errorCorreo = null, mensajeExito = null) }
    fun onClaveActualChange(v: String) =
        _estado.update { it.copy(claveActual = v, errorClaveActual = null, errorGeneral = null) }
    fun onNuevaClaveChange(v: String) = _estado.update { it.copy(nuevaClave = v, errorNuevaClave = null) }
    fun onConfirmarChange(v: String) = _estado.update { it.copy(confirmar = v, errorConfirmar = null) }

    fun guardar() {
        val s = _estado.value
        val conErrores = s.copy(
            errorNombre = ValidacionCuenta.nombre(s.nombre),
            errorCorreo = Validaciones.correo(s.correo),
            errorClaveActual = Validaciones.clave(s.claveActual),
            errorNuevaClave = ValidacionCuenta.claveOpcional(s.nuevaClave),
            errorConfirmar = ValidacionCuenta.confirmar(s.nuevaClave, s.confirmar)
        )
        val hayErrores = listOf(
            conErrores.errorNombre, conErrores.errorCorreo, conErrores.errorClaveActual,
            conErrores.errorNuevaClave, conErrores.errorConfirmar
        ).any { it != null }
        if (hayErrores) {
            _estado.value = conErrores
            return
        }

        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null, mensajeExito = null) }
            CuentaRepositorio.actualizarPerfil(
                PerfilRequest(
                    nombre = s.nombre.trim(),
                    correo = s.correo.trim(),
                    claveActual = s.claveActual,
                    nuevaClave = s.nuevaClave.ifEmpty { null }
                )
            )
                .onSuccess {
                    // Se limpian las contraseñas para no dejarlas escritas en pantalla
                    _estado.update {
                        it.copy(claveActual = "", nuevaClave = "", confirmar = "", mensajeExito = "Perfil actualizado")
                    }
                }
                .onFailure { e -> _estado.update { it.copy(errorGeneral = e.message) } }
            _estado.update { it.copy(cargando = false) }
        }
    }
}
