package com.bexai.inventario.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bexai.inventario.data.remote.ModoConexion
import com.bexai.inventario.data.remote.ServerConfigState
import com.bexai.inventario.ui.theme.AlertaQuiebre
import com.bexai.inventario.ui.theme.StockAjuste
import com.bexai.inventario.ui.theme.StockEntrada
import com.bexai.inventario.viewmodel.ServerConfigViewModel

@Composable
fun EstadoServidorBanner(
    config: ServerConfigState,
    onClickConfigurar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icono = when {
        !config.usaBackendRemoto -> Icons.Filled.Storage
        config.conectadoBackend -> Icons.Filled.CloudDone
        else -> Icons.Filled.CloudOff
    }
    val color = when {
        !config.usaBackendRemoto -> StockAjuste
        config.conectadoBackend -> StockEntrada
        else -> AlertaQuiebre
    }
    val titulo = when {
        !config.usaBackendRemoto -> "Modo Local Offline (Room)"
        config.conectadoBackend -> "Conectado en tiempo real • ${config.modo.titulo}"
        else -> "Sin conexión • ${config.modo.titulo}"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClickConfigurar() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.labelLarge,
                    color = color,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (config.usaBackendRemoto) config.baseUrl else "Datos locales independientes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "Configurar servidor",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun ServerConfigDialog(
    onDismiss: () -> Unit,
    viewModel: ServerConfigViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.sincronizarDesdeConfigActual()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Dns, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Conexión Backend BexAI", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Selecciona si deseas conectarte a los microservicios en Local, en la Nube (Railway / Render + Supabase) o trabajar Offline:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ModoConexion.entries.forEach { modo ->
                    FilterChip(
                        selected = state.modo == modo,
                        onClick = { viewModel.onModoSeleccionado(modo) },
                        label = {
                            Column(modifier = Modifier.padding(vertical = 2.dp)) {
                                Text(modo.titulo, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(
                                    modo.descripcion,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (state.modo != ModoConexion.SOLO_LOCAL_OFFLINE) {
                    OutlinedTextField(
                        value = state.urlTexto,
                        onValueChange = { viewModel.onUrlChange(it) },
                        label = { Text("URL API Gateway") },
                        placeholder = { Text("https://tu-gateway.onrender.com/api/") },
                        isError = state.errorUrl != null,
                        supportingText = { state.errorUrl?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sincronización en tiempo real", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                            Text(
                                "Actualiza catálogo, movimientos y alertas automáticamente cada 4s",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.syncTiempoReal,
                            onCheckedChange = { viewModel.onSyncTiempoRealChange(it) }
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.probarConexion() },
                        enabled = !state.probando,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.probando) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text("Probar conexión /api/health")
                    }
                }

                state.resultadoPrueba?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (msg.startsWith("Conectado")) StockEntrada else AlertaQuiebre
                    )
                }

                state.saludDetectada?.microservices?.let { svcs ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Estado de Microservicios:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            svcs.forEach { (nombre, info) ->
                                val ok = info.status == "UP"
                                Text(
                                    text = "• $nombre: ${info.status ?: "UNKNOWN"}",
                                    fontSize = 12.sp,
                                    color = if (ok) StockEntrada else AlertaQuiebre
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { viewModel.guardarYConectar(onDismiss) },
                enabled = !state.probando
            ) {
                Text("Guardar y Aplicar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}
