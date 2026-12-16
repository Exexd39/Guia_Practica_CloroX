package com.example.cloroapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.cloroapp.ui.theme.AzulPrincipal
import com.example.cloroapp.ui.theme.Blanco
import com.example.cloroapp.ui.theme.EstadoCritico
import com.example.cloroapp.ui.theme.EstadoNormal
import com.example.cloroapp.ui.theme.TextoOscuro
import com.example.cloroapp.ui.theme.TextoSecundario

// Piezas que comparten las pantallas de registro, recuperación y perfil

@Composable
fun EncabezadoFormulario(titulo: String, subtitulo: String, onVolver: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        TextButton(onClick = onVolver) { Text("← Volver", color = AzulPrincipal) }
        Text(titulo, style = MaterialTheme.typography.headlineMedium, color = TextoOscuro)
        Text(subtitulo, style = MaterialTheme.typography.bodyMedium, color = TextoSecundario)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

// Mensaje de error con ícono (para errores del servidor o de campos que no son de texto)
@Composable
fun MensajeError(texto: String?) {
    if (texto == null) return
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Error, contentDescription = "Error", tint = EstadoCritico, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(texto, style = MaterialTheme.typography.bodySmall, color = EstadoCritico)
    }
}

@Composable
fun BotonPrincipal(texto: String, cargando: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !cargando,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = AzulPrincipal)
    ) {
        Text(if (cargando) "Enviando..." else texto, color = Blanco)
    }
}

// Se muestra cuando el formulario terminó bien (registro o recuperación)
@Composable
fun TarjetaExito(titulo: String, detalle: String, textoBoton: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = EstadoNormal,
            modifier = Modifier.size(72.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(titulo, style = MaterialTheme.typography.headlineSmall, color = TextoOscuro)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            detalle,
            style = MaterialTheme.typography.bodyMedium,
            color = TextoSecundario,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        BotonPrincipal(texto = textoBoton, cargando = false, onClick = onClick)
    }
}
