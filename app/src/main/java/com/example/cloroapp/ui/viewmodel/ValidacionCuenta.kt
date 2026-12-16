package com.example.cloroapp.ui.viewmodel

// Validaciones de registro, recuperación de contraseña y perfil.
// Igual que Validaciones: devuelven el mensaje de error, o null si está bien.
object ValidacionCuenta {
    const val MIN_CLAVE = 4   // el mismo mínimo que exige usuario-service

    fun nombre(valor: String): String? = when {
        valor.isBlank() -> "Ingresa tu nombre"
        valor.trim().length < 3 -> "El nombre debe tener al menos 3 letras"
        else -> null
    }

    fun claveNueva(valor: String): String? = when {
        valor.isEmpty() -> "Ingresa una contraseña"
        valor.length < MIN_CLAVE -> "La contraseña debe tener al menos $MIN_CLAVE caracteres"
        else -> null
    }

    // En el perfil la nueva contraseña es opcional: vacía = no cambiarla
    fun claveOpcional(valor: String): String? =
        if (valor.isEmpty()) null else claveNueva(valor)

    fun confirmar(clave: String, repetida: String): String? =
        if (clave != repetida) "Las contraseñas no coinciden" else null

    fun pregunta(valor: String): String? =
        if (valor.isBlank()) "Elige una pregunta secreta" else null

    fun respuesta(valor: String): String? = when {
        valor.isBlank() -> "Escribe la respuesta"
        valor.trim().length < 2 -> "La respuesta es muy corta"
        else -> null
    }
}
