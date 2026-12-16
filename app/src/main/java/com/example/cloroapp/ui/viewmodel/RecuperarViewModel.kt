package com.example.cloroapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloroapp.data.usuarios.CuentaRepositorio
import com.example.cloroapp.data.usuarios.RecuperarRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// La recuperación tiene dos pasos:
// 1) escribir el correo y traer la pregunta secreta
// 2) responderla y elegir la nueva contraseña
data class RecuperarUiState(
    val correo: String = "",
    val pregunta: String? = null,          // null = todavía estamos en el paso 1
    val respuesta: String = "",
    val nuevaClave: String = "",
    val confirmar: String = "",
    val errorCorreo: String? = null,
    val errorRespuesta: String? = null,
    val errorClave: String? = null,
    val errorConfirmar: String? = null,
    val errorGeneral: String? = null,
    val cargando: Boolean = false,
    val recuperada: Boolean = false
)

class RecuperarViewModel : ViewModel() {
    private val _estado = MutableStateFlow(RecuperarUiState())
    val estado: StateFlow<RecuperarUiState> = _estado

    // Si cambia el correo se vuelve al paso 1
    fun onCorreoChange(v: String) =
        _estado.update { it.copy(correo = v, pregunta = null, errorCorreo = null, errorGeneral = null) }
    fun onRespuestaChange(v: String) = _estado.update { it.copy(respuesta = v, errorRespuesta = null, errorGeneral = null) }
    fun onClaveChange(v: String) = _estado.update { it.copy(nuevaClave = v, errorClave = null) }
    fun onConfirmarChange(v: String) = _estado.update { it.copy(confirmar = v, errorConfirmar = null) }

    // Paso 1
    fun buscarPregunta() {
        val error = Validaciones.correo(_estado.value.correo)
        if (error != null) {
            _estado.update { it.copy(errorCorreo = error) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null) }
            CuentaRepositorio.buscarPregunta(_estado.value.correo)
                .onSuccess { p -> _estado.update { it.copy(pregunta = p) } }
                .onFailure { e -> _estado.update { it.copy(errorGeneral = e.message) } }
            _estado.update { it.copy(cargando = false) }
        }
    }

    // Paso 2
    fun cambiarClave() {
        val s = _estado.value
        if (s.pregunta == null) return
        val errorRespuesta = ValidacionCuenta.respuesta(s.respuesta)
        val errorClave = ValidacionCuenta.claveNueva(s.nuevaClave)
        val errorConfirmar = ValidacionCuenta.confirmar(s.nuevaClave, s.confirmar)
        if (errorRespuesta != null || errorClave != null || errorConfirmar != null) {
            _estado.update {
                it.copy(errorRespuesta = errorRespuesta, errorClave = errorClave, errorConfirmar = errorConfirmar)
            }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null) }
            CuentaRepositorio.recuperar(RecuperarRequest(s.correo.trim(), s.respuesta.trim(), s.nuevaClave))
                .onSuccess { _estado.update { it.copy(recuperada = true) } }
                .onFailure { e -> _estado.update { it.copy(errorGeneral = e.message) } }
            _estado.update { it.copy(cargando = false) }
        }
    }
}
