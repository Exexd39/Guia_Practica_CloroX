package com.example.cloroapp.ui.viewmodel

// Validaciones del formulario de puntos (mismas reglas que medicion-service)
object ValidacionPunto {
    val TIPOS = listOf("TANQUE", "LINEA", "BEBEDERO")

    fun codigo(valor: String): String? =
        if (valor.isBlank()) "Ingresa el código" else null

    fun nombre(valor: String): String? {
        val largo = valor.trim().length
        return when {
            largo == 0 -> "Ingresa el nombre"
            largo < 3 -> "El nombre debe tener al menos 3 caracteres"
            largo > 60 -> "El nombre no puede superar 60 caracteres"
            else -> null
        }
    }

    fun tipo(valor: String): String? =
        if (valor in TIPOS) null else "Elige un tipo válido"
}
