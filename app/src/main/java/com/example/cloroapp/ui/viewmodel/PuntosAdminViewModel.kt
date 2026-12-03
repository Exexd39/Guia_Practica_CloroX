package com.example.cloroapp.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloroapp.data.puntos.PuntoDto
import com.example.cloroapp.data.puntos.PuntoRequest
import com.example.cloroapp.data.puntos.PuntosAdminRepositorio
import com.example.cloroapp.data.usuarios.mensajeUsuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PuntosAdminUiState(
    val idGranja: String = "g1",
    val puntos: List<PuntoDto> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null
)

class PuntosAdminViewModel : ViewModel() {
    private val _estado = MutableStateFlow(PuntosAdminUiState())
    val estado: StateFlow<PuntosAdminUiState> = _estado

    init {
        cargar()
    }

    fun elegirGranja(idGranja: String) {
        _estado.update { it.copy(idGranja = idGranja, puntos = emptyList()) }
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            PuntosAdminRepositorio.listar(_estado.value.idGranja)
                .onSuccess { lista -> _estado.update { it.copy(puntos = lista) } }
                .onFailure { e -> _estado.update { it.copy(error = e.mensajeUsuario()) } }
            _estado.update { it.copy(cargando = false) }
        }
    }

    // id == null significa crear; si trae id, es editar
    fun guardar(id: String?, datos: PuntoRequest, alGuardar: () -> Unit) {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            val resultado = if (id == null) {
                PuntosAdminRepositorio.crear(datos)
            } else {
                PuntosAdminRepositorio.actualizar(id, datos)
            }
            resultado
                .onSuccess {
                    alGuardar()
                    cargar()
                }
                .onFailure { e ->
                    _estado.update { it.copy(cargando = false, error = e.mensajeUsuario()) }
                }
        }
    }

    fun eliminar(id: String) {
        viewModelScope.launch {
            PuntosAdminRepositorio.eliminar(id)
                .onSuccess { cargar() }
                .onFailure { e -> _estado.update { it.copy(error = e.mensajeUsuario()) } }
        }
    }
}
