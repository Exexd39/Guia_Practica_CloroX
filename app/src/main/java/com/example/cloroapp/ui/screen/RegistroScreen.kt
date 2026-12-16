package com.example.cloroapp.ui.screen

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cloroapp.ui.components.BotonPrincipal
import com.example.cloroapp.ui.components.CampoValidado
import com.example.cloroapp.ui.components.EncabezadoFormulario
import com.example.cloroapp.ui.components.MensajeError
import com.example.cloroapp.ui.components.TarjetaExito
import com.example.cloroapp.ui.theme.FondoClaro
import com.example.cloroapp.ui.theme.TextoOscuro
import com.example.cloroapp.ui.viewmodel.PREGUNTAS_SECRETAS
import com.example.cloroapp.ui.viewmodel.RegistroViewModel

@Composable
fun RegistroScreen(
    onVolver: () -> Unit,
    vm: RegistroViewModel = viewModel()
) {
    val estado by vm.estado.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoClaro)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        // Animación: el formulario se desvanece y aparece la tarjeta de éxito
        Crossfade(targetState = estado.registrado, label = "registro") { registrado ->
            if (registrado) {
                TarjetaExito(
                    titulo = "¡Cuenta creada!",
                    detalle = "Ya puedes iniciar sesión con ${estado.correo.trim()}.\n" +
                        "Tu cuenta es de Operario: un administrador te asignará tus granjas.",
                    textoBoton = "Ir a iniciar sesión",
                    onClick = onVolver
                )
            } else {
                Column {
                    EncabezadoFormulario(
                        titulo = "Crear cuenta",
                        subtitulo = "Las cuentas nuevas quedan con el rol Operario.",
                        onVolver = onVolver
                    )

                    CampoValidado(estado.nombre, vm::onNombreChange, "Nombre completo", estado.errorNombre)
                    CampoValidado(
                        estado.correo, vm::onCorreoChange, "Correo", estado.errorCorreo,
                        teclado = KeyboardType.Email
                    )
                    CampoValidado(
                        estado.clave, vm::onClaveChange, "Contraseña (mínimo 4)", estado.errorClave,
                        teclado = KeyboardType.Password, esClave = true
                    )
                    CampoValidado(
                        estado.confirmar, vm::onConfirmarChange, "Repite la contraseña", estado.errorConfirmar,
                        teclado = KeyboardType.Password, esClave = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Pregunta secreta (para recuperar tu contraseña)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextoOscuro
                    )
                    PREGUNTAS_SECRETAS.forEach { opcion ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = estado.pregunta == opcion,
                                    onClick = { vm.onPreguntaChange(opcion) },
                                    role = Role.RadioButton
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = estado.pregunta == opcion, onClick = null)
                            Text(opcion, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    MensajeError(estado.errorPregunta)

                    CampoValidado(estado.respuesta, vm::onRespuestaChange, "Respuesta", estado.errorRespuesta)

                    MensajeError(estado.errorGeneral)
                    Spacer(modifier = Modifier.height(12.dp))
                    BotonPrincipal(texto = "Crear cuenta", cargando = estado.cargando, onClick = vm::registrar)
                }
            }
        }
    }
}
