package com.example.cloroapp.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cloroapp.ui.components.BotonPrincipal
import com.example.cloroapp.ui.components.CampoValidado
import com.example.cloroapp.ui.components.EncabezadoFormulario
import com.example.cloroapp.ui.components.MensajeError
import com.example.cloroapp.ui.components.TarjetaExito
import com.example.cloroapp.ui.theme.AzulPrincipal
import com.example.cloroapp.ui.theme.Blanco
import com.example.cloroapp.ui.theme.FondoClaro
import com.example.cloroapp.ui.viewmodel.RecuperarViewModel

@Composable
fun RecuperarScreen(
    onVolver: () -> Unit,
    vm: RecuperarViewModel = viewModel()
) {
    val estado by vm.estado.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoClaro)
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Crossfade(targetState = estado.recuperada, label = "recuperar") { recuperada ->
            if (recuperada) {
                TarjetaExito(
                    titulo = "Contraseña actualizada",
                    detalle = "Ya puedes iniciar sesión con tu nueva contraseña.",
                    textoBoton = "Ir a iniciar sesión",
                    onClick = onVolver
                )
            } else {
                Column {
                    EncabezadoFormulario(
                        titulo = "Recuperar contraseña",
                        subtitulo = "Responde tu pregunta secreta para elegir una contraseña nueva.",
                        onVolver = onVolver
                    )

                    // Paso 1: correo
                    CampoValidado(
                        estado.correo, vm::onCorreoChange, "Correo de tu cuenta", estado.errorCorreo,
                        teclado = KeyboardType.Email
                    )
                    if (estado.pregunta == null) {
                        MensajeError(estado.errorGeneral)
                        Spacer(modifier = Modifier.height(8.dp))
                        BotonPrincipal(texto = "Buscar mi pregunta", cargando = estado.cargando, onClick = vm::buscarPregunta)
                    }

                    // Paso 2: aparece con animación cuando llega la pregunta
                    AnimatedVisibility(
                        visible = estado.pregunta != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = AzulPrincipal)
                            ) {
                                Text(
                                    text = estado.pregunta.orEmpty(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Blanco,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            CampoValidado(estado.respuesta, vm::onRespuestaChange, "Tu respuesta", estado.errorRespuesta)
                            CampoValidado(
                                estado.nuevaClave, vm::onClaveChange, "Nueva contraseña (mínimo 4)", estado.errorClave,
                                teclado = KeyboardType.Password, esClave = true
                            )
                            CampoValidado(
                                estado.confirmar, vm::onConfirmarChange, "Repite la nueva contraseña", estado.errorConfirmar,
                                teclado = KeyboardType.Password, esClave = true
                            )
                            MensajeError(estado.errorGeneral)
                            Spacer(modifier = Modifier.height(8.dp))
                            BotonPrincipal(texto = "Cambiar contraseña", cargando = estado.cargando, onClick = vm::cambiarClave)
                        }
                    }
                }
            }
        }
    }
}
