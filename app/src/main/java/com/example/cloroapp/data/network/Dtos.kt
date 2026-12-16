package com.example.cloroapp.data.network

import com.example.cloroapp.data.model.Alerta
import com.example.cloroapp.data.model.EstadoCloro
import com.example.cloroapp.data.model.Granja
import com.example.cloroapp.data.model.PuntoMedicion
import com.example.cloroapp.data.model.Rol
import com.example.cloroapp.data.model.TipoDesviacion
import com.example.cloroapp.data.model.TipoPunto
import com.example.cloroapp.data.model.Usuario


// Esto lo mandamos al servidor
data class LoginRequest(
    val correo: String,
    val clave: String
)

// Se recibe sin clave
data class UsuarioDto(
    val id: String,
    val nombre: String,
    val correo: String,
    val rol: String,
    val granjasAsignadas: List<String>
)

// Spring Boot manda camelCase (idPunto, nivelCloro, fechaHora...) — sin guiones bajos
data class AlertaDto(
    val id: String,
    val idPunto: String,
    val idGranja: String,
    val gravedad: String,
    val desviacion: String,
    val nivelCloro: Double,
    val estado: String,
    val fechaHora: String
)

data class AccionDto(
    val id: String,
    val idPunto: String,
    val idAlerta: String?,
    val tipo: String,
    val observaciones: String,
    val responsable: String,
    val rol: String,
    val fecha: String,
    val hora: String
)

data class AccionRequest(
    val idPunto: String,
    val idUsuario: String,
    val tipo: String,
    val observaciones: String
)

data class CierreRequest(
    val idUsuario: String
)

data class MedicionRequest(
    val idPunto: String,
    val nivelCloro: Double,
    val fechaHora: String?
)

data class MedicionResultadoDto(val estado: String)

data class RespuestaMedicionDto(
    val datos: MedicionResultadoDto,
    val alerta: AlertaDto?
)

fun AlertaDto.aModelo(tieneAccion: Boolean) = Alerta(
    id = id,
    idPunto = idPunto,
    idGranja = idGranja,
    gravedad = EstadoCloro.entries.firstOrNull { it.name.equals(gravedad, ignoreCase = true) }
        ?: EstadoCloro.ADVERTENCIA,
    desviacion = TipoDesviacion.entries.firstOrNull {
        it.name.equals(
            desviacion,
            ignoreCase = true
        )
    }
        ?: TipoDesviacion.NINGUNA,
    nivelCloro = nivelCloro,
    fechaHora = fechaHora,
    tieneAccion = tieneAccion
)

// Convierte el DTO al model que usamos en pantalla
fun UsuarioDto.aModelo() = Usuario(
    id = id,
    nombre = nombre,
    correo = correo,
    clave = "",
    // Si el servidor manda un rol que la app no conoce, no se cae: queda como OPERARIO
    rol = Rol.entries.firstOrNull { it.name.equals(rol, ignoreCase = true) } ?: Rol.OPERARIO,
    granjasAsignadas = granjasAsignadas
)

data class PuntoDto(
    val id: String,
    val codigo: String,
    val nombre: String,
    val tipo: String,
    val ubicacion: String,
    val cloroLibre: Double,
    val fecha: String,
    val hora: String
)

data class MedicionDto(
    val nivelCloro: Double,
    val fechaHora: String
)

data class GranjaDto(
    val id: String,
    val nombre: String,
    val puntos: List<PuntoDto>
)

fun PuntoDto.aModelo() = PuntoMedicion(
    id = id,
    codigo = codigo,
    nombre = nombre,
    tipo = TipoPunto.entries.firstOrNull { it.name.equals(tipo, ignoreCase = true) }
        ?: TipoPunto.LINEA,
    ubicacion = ubicacion,
    cloroLibre = cloroLibre,
    fecha = fecha,
    hora = hora
)

fun GranjaDto.aModelo() = Granja(id, nombre, puntos.map { it.aModelo() })