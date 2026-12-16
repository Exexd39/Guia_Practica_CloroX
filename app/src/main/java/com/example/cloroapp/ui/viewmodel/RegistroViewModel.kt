package com.example.cloroapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloroapp.data.usuarios.CuentaRepositorio
import com.example.cloroapp.data.usuarios.RegistroRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Preguntas secretas que se ofrecen al registrarse
val PREGUNTAS_SECRETAS = listOf(
    "¿Cómo se llamaba tu primera mascota?",
    "¿En qué ciudad naciste?",
    "¿Cuál es tu comida favorita?"
)

data class RegistroUiState(
    val nombre: String = "",
    val correo: String = "",
    val clave: String = "",
    val confirmar: String = "",
    val pregunta: String = "",
    val respuesta: String = "",
    val errorNombre: String? = null,
    val errorCorreo: String? = null,
    val errorClave: String? = null,
    val errorConfirmar: String? = null,
    val errorPregunta: String? = null,
    val errorRespuesta: String? = null,
    val errorGeneral: String? = null,
    val cargando: Boolean = false,
    val registrado: Boolean = false
)

class RegistroViewModel : ViewModel() {
    private val _estado = MutableStateFlow(RegistroUiState())
    val estado: StateFlow<RegistroUiState> = _estado

    // Cada cambio limpia el error de su campo
    fun onNombreChange(v: String) = _estado.update { it.copy(nombre = v, errorNombre = null, errorGeneral = null) }
    fun onCorreoChange(v: String) = _estado.update { it.copy(correo = v, errorCorreo = null, errorGeneral = null) }
    fun onClaveChange(v: String) = _estado.update { it.copy(clave = v, errorClave = null) }
    fun onConfirmarChange(v: String) = _estado.update { it.copy(confirmar = v, errorConfirmar = null) }
    fun onPreguntaChange(v: String) = _estado.update { it.copy(pregunta = v, errorPregunta = null) }
    fun onRespuestaChange(v: String) = _estado.update { it.copy(respuesta = v, errorRespuesta = null) }

    fun registrar() {
        val s = _estado.value
        val conErrores = s.copy(
            errorNombre = ValidacionCuenta.nombre(s.nombre),
            errorCorreo = Validaciones.correo(s.correo),
            errorClave = ValidacionCuenta.claveNueva(s.clave),
            errorConfirmar = ValidacionCuenta.confirmar(s.clave, s.confirmar),
            errorPregunta = ValidacionCuenta.pregunta(s.pregunta),
            errorRespuesta = ValidacionCuenta.respuesta(s.respuesta)
        )
        val hayErrores = listOf(
            conErrores.errorNombre, conErrores.errorCorreo, conErrores.errorClave,
            conErrores.errorConfirmar, conErrores.errorPregunta, conErrores.errorRespuesta
        ).any { it != null }
        if (hayErrores) {
            _estado.value = conErrores
            return
        }

        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null) }
            CuentaRepositorio.registrar(
                RegistroRequest(
                    nombre = s.nombre.trim(),
                    correo = s.correo.trim(),
                    clave = s.clave,
                    pregunta = s.pregunta,
                    respuesta = s.respuesta.trim()
                )
            )
                .onSuccess { _estado.update { it.copy(registrado = true) } }
                .onFailure { e -> _estado.update { it.copy(errorGeneral = e.message) } }
            _estado.update { it.copy(cargando = false) }
        }
    }
}
