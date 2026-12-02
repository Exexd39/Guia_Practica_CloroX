package com.example.cloroapp.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cloroapp.data.puntos.PuntoDto
import com.example.cloroapp.data.puntos.PuntoRequest
import com.example.cloroapp.ui.viewmodel.PuntosAdminViewModel
import com.example.cloroapp.ui.viewmodel.ValidacionPunto

private val GRANJAS_PUNTOS = listOf("g1", "g2", "g3")

@Composable
fun PuntosAdminScreen(
    onVolver: () -> Unit,
    viewModel: PuntosAdminViewModel = viewModel()
) {
    val estado by viewModel.estado.collectAsState()
    var formularioAbierto by remember { mutableStateOf(false) }
    var puntoEditando by remember { mutableStateOf<PuntoDto?>(null) }
    var puntoAEliminar by remember { mutableStateOf<PuntoDto?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                puntoEditando = null
                formularioAbierto = true
            }) {
                Icon(Icons.Default.Add, contentDescription = "Nuevo punto")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onVolver) { Text("Volver") }
                Text("Puntos de medición", style = MaterialTheme.typography.headlineSmall)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GRANJAS_PUNTOS.forEach { granja ->
                    FilterChip(
                        selected = estado.idGranja == granja,
                        onClick = { viewModel.elegirGranja(granja) },
                        label = { Text(granja) }
                    )
                }
            }

            if (estado.cargando) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
            }

            estado.error?.let { mensaje ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(mensaje, color = MaterialTheme.colorScheme.error)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(estado.puntos, key = { it.id }) { punto ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(punto.nombre, style = MaterialTheme.typography.titleMedium)
                                Text("${punto.codigo} · ${punto.tipo}", style = MaterialTheme.typography.bodyMedium)
                                punto.ubicacion?.takeIf { it.isNotBlank() }?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            IconButton(onClick = {
                                puntoEditando = punto
                                formularioAbierto = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Editar")
                            }
                            IconButton(onClick = { puntoAEliminar = punto }) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                            }
                        }
                    }
                }
            }
        }
    }

    if (formularioAbierto) {
        FormularioPunto(
            punto = puntoEditando,
            idGranja = estado.idGranja,
            cargando = estado.cargando,
            onCancelar = { formularioAbierto = false },
            onGuardar = { datos ->
                viewModel.guardar(puntoEditando?.id, datos) { formularioAbierto = false }
            }
        )
    }

    puntoAEliminar?.let { punto ->
        AlertDialog(
            onDismissRequest = { puntoAEliminar = null },
            title = { Text("Eliminar punto") },
            text = { Text("¿Seguro que quieres eliminar ${punto.codigo} (${punto.nombre})?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.eliminar(punto.id)
                    puntoAEliminar = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { puntoAEliminar = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun CampoConError(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    error: String?
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        isError = error != null,
        supportingText = { error?.let { Text(it) } },
        trailingIcon = {
            if (error != null) {
                Icon(Icons.Default.Warning, contentDescription = "Error", tint = MaterialTheme.colorScheme.error)
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun FormularioPunto(
    punto: PuntoDto?,
    idGranja: String,
    cargando: Boolean,
    onCancelar: () -> Unit,
    onGuardar: (PuntoRequest) -> Unit
) {
    val esNuevo = punto == null
    var codigo by remember { mutableStateOf(punto?.codigo ?: "") }
    var nombre by remember { mutableStateOf(punto?.nombre ?: "") }
    var tipo by remember { mutableStateOf(punto?.tipo ?: "TANQUE") }
    var ubicacion by remember { mutableStateOf(punto?.ubicacion ?: "") }
    var errorCodigo by remember { mutableStateOf<String?>(null) }
    var errorNombre by remember { mutableStateOf<String?>(null) }
    var errorTipo by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(if (esNuevo) "Nuevo punto" else "Editar punto") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Granja: ${punto?.idGranja ?: idGranja}", style = MaterialTheme.typography.labelLarge)
                CampoConError(codigo, { codigo = it; errorCodigo = null }, "Código", errorCodigo)
                CampoConError(nombre, { nombre = it; errorNombre = null }, "Nombre", errorNombre)
                OutlinedTextField(
                    value = ubicacion,
                    onValueChange = { ubicacion = it },
                    label = { Text("Ubicación (opcional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Text("Tipo", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ValidacionPunto.TIPOS.forEach { opcion ->
                        FilterChip(
                            selected = tipo == opcion,
                            onClick = { tipo = opcion; errorTipo = null },
                            label = { Text(opcion) }
                        )
                    }
                }
                errorTipo?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !cargando,
                onClick = {
                    errorCodigo = ValidacionPunto.codigo(codigo)
                    errorNombre = ValidacionPunto.nombre(nombre)
                    errorTipo = ValidacionPunto.tipo(tipo)
                    if (errorCodigo == null && errorNombre == null && errorTipo == null) {
                        onGuardar(
                            PuntoRequest(
                                idGranja = punto?.idGranja ?: idGranja,
                                codigo = codigo.trim(),
                                nombre = nombre.trim(),
                                tipo = tipo,
                                ubicacion = ubicacion.trim().ifBlank { null }
                            )
                        )
                    }
                }
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text("Cancelar") }
        }
    )
}
