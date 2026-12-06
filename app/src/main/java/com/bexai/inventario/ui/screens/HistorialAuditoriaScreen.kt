package com.bexai.inventario.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bexai.inventario.ui.theme.AlertaQuiebre
import com.bexai.inventario.ui.theme.StockAjuste
import com.bexai.inventario.ui.theme.StockConteo
import com.bexai.inventario.ui.theme.StockEntrada
import com.bexai.inventario.ui.theme.StockSalida
import com.bexai.inventario.viewmodel.MovimientoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialAuditoriaScreen(
    navController: NavController,
    movimientoViewModel: MovimientoViewModel = viewModel()
) {
    val state by movimientoViewModel.uiState.collectAsStateWithLifecycle()
    val movimientos by movimientoViewModel.movimientosRecientes.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.mensajeExito, state.mensajeError) {
        state.mensajeExito?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            movimientoViewModel.limpiarMensajes()
        }
        state.mensajeError?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            movimientoViewModel.limpiarMensajes()
        }
    }

    if (state.editState.visible) {
        AlertDialog(
            onDismissRequest = { movimientoViewModel.cerrarEditarObservaciones() },
            title = { Text("Editar Observaciones", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = state.editState.observaciones,
                        onValueChange = { movimientoViewModel.onEditObservacionesChange(it) },
                        label = { Text("Observaciones / Motivo") },
                        isError = state.editState.errorObservaciones != null,
                        supportingText = { state.editState.errorObservaciones?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(onClick = { movimientoViewModel.guardarObservacionesEditadas() }) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { movimientoViewModel.cerrarEditarObservaciones() }) {
                    Text("Cancelar")
                }
            }
        )
    }

    state.movimientoPendienteEliminar?.let { mov ->
        AlertDialog(
            onDismissRequest = { movimientoViewModel.cancelarEliminarMovimiento() },
            title = { Text("Eliminar Registro", fontWeight = FontWeight.Bold) },
            text = { Text("¿Desea eliminar el registro de ${mov.tipoMovimiento} (#${mov.id}) del historial?") },
            confirmButton = {
                TextButton(onClick = { movimientoViewModel.confirmarEliminarMovimiento() }) {
                    Text("Eliminar", color = AlertaQuiebre, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { movimientoViewModel.cancelarEliminarMovimiento() }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Trazabilidad y Auditoría") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Registro histórico en tiempo real (${movimientos.size} transacciones):",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            if (movimientos.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.CompareArrows,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Text(
                            text = "Aún no se han registrado movimientos de inventario",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Realice entradas, salidas o conteos para generar registros de auditoría.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(movimientos, key = { it.id }) { mov ->
                        val colorTipo = when (mov.tipoMovimiento) {
                            "ENTRADA" -> StockEntrada
                            "SALIDA" -> StockSalida
                            "AJUSTE" -> StockAjuste
                            else -> StockConteo
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = mov.tipoMovimiento,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorTipo
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Cant: ${mov.cantidad}",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colorTipo
                                        )
                                        IconButton(onClick = { movimientoViewModel.abrirEditarObservaciones(mov) }) {
                                            Icon(
                                                imageVector = Icons.Filled.Edit,
                                                contentDescription = "Editar observaciones",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = { movimientoViewModel.solicitarEliminarMovimiento(mov) }) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "Eliminar movimiento",
                                                tint = AlertaQuiebre
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Producto ID: #${mov.productoId} • Tienda ID: #${mov.tiendaId}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Fecha/Hora (UTC): ${mov.fechaHoraUtc}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Operador Registrador: ${mov.operadorAnonimoId}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                                if (mov.observaciones.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Obs: ${mov.observaciones}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}
