package com.example.cloroapp.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cloroapp.data.model.SesionActual
import com.example.cloroapp.ui.components.BotonPrincipal
import com.example.cloroapp.ui.components.CampoValidado
import com.example.cloroapp.ui.components.EncabezadoFormulario
import com.example.cloroapp.ui.components.MensajeError
import com.example.cloroapp.ui.theme.Blanco
import com.example.cloroapp.ui.theme.EstadoNormal
import com.example.cloroapp.ui.theme.FondoClaro
import com.example.cloroapp.ui.theme.TextoOscuro
import com.example.cloroapp.ui.theme.TextoSecundario
import com.example.cloroapp.ui.viewmodel.PerfilViewModel

@Composable
fun PerfilScreen(
    onVolver: () -> Unit,
    vm: PerfilViewModel = viewModel()
) {
    val estado by vm.estado.collectAsState()
    val usuario = SesionActual.usuario

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoClaro)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        EncabezadoFormulario(
            titulo = "Mi perfil",
            subtitulo = "Puedes cambiar tu nombre, correo y contraseña.",
            onVolver = onVolver
        )

        // El rol y las granjas solo los cambia el administrador
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Blanco)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Rol: ${SesionActual.rol.nombre}", style = MaterialTheme.typography.titleMedium, color = TextoOscuro)
                Text(SesionActual.rol.descripcion, style = MaterialTheme.typography.bodySmall, color = TextoSecundario)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Granjas: ${usuario?.granjasAsignadas?.joinToString().orEmpty().ifEmpty { "sin asignar" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSecundario
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        CampoValidado(estado.nombre, vm::onNombreChange, "Nombre", estado.errorNombre)
        CampoValidado(estado.correo, vm::onCorreoChange, "Correo", estado.errorCorreo, teclado = KeyboardType.Email)
        CampoValidado(
            estado.claveActual, vm::onClaveActualChange, "Contraseña actual (obligatoria)", estado.errorClaveActual,
            teclado = KeyboardType.Password, esClave = true
        )
        CampoValidado(
            estado.nuevaClave, vm::onNuevaClaveChange, "Nueva contraseña (vacía = no cambiar)", estado.errorNuevaClave,
            teclado = KeyboardType.Password, esClave = true
        )
        CampoValidado(
            estado.confirmar, vm::onConfirmarChange, "Repite la nueva contraseña", estado.errorConfirmar,
            teclado = KeyboardType.Password, esClave = true
        )

        // Animación: el mensaje de éxito aparece y desaparece suavemente
        AnimatedVisibility(visible = estado.mensajeExito != null, enter = fadeIn(), exit = fadeOut()) {
            Row(
                modifier = Modifier.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EstadoNormal, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(estado.mensajeExito.orEmpty(), color = EstadoNormal, style = MaterialTheme.typography.bodyMedium)
            }
        }
        MensajeError(estado.errorGeneral)

        Spacer(modifier = Modifier.height(12.dp))
        BotonPrincipal(texto = "Guardar cambios", cargando = estado.cargando, onClick = vm::guardar)
    }
}
