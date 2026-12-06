package com.bexai.inventario.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bexai.inventario.data.model.SesionUsuario
import com.bexai.inventario.ui.components.BotonAccion
import com.bexai.inventario.ui.theme.AlertaQuiebre
import com.bexai.inventario.ui.theme.StockAjuste
import com.bexai.inventario.ui.theme.StockConteo
import com.bexai.inventario.ui.theme.StockEntrada
import com.bexai.inventario.ui.theme.StockSalida
import com.bexai.inventario.viewmodel.MovimientoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistroMovimientoScreen(
    navController: NavController,
    productoId: Int,
    tiendaId: Int,
    movimientoViewModel: MovimientoViewModel = viewModel()
) {
    val state by movimientoViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val rolActual = SesionUsuario.rolActual
    val operadorActual = SesionUsuario.operadorId

    LaunchedEffect(productoId) {
        movimientoViewModel.cargarProducto(productoId)
    }

    LaunchedEffect(state.mensajeExito, state.mensajeError) {
        state.mensajeExito?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            movimientoViewModel.limpiarMensajes()
            navController.popBackStack()
        }
        state.mensajeError?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            movimientoViewModel.limpiarMensajes()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Registrar Movimiento") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .animateContentSize()
        ) {
            // Fila de información del usuario autenticado (RBAC)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Column {
                            Text(
                                text = "Operador: $operadorActual",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Perfil: ${rolActual.titulo}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val producto = state.productoActual

            if (producto != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = producto.nombre,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Código Interno: ${producto.codigoInterno} • Barras: ${producto.codigoBarras}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Stock actual: ${producto.stockActual} un.",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (producto.stockActual <= producto.stockMinimo) AlertaQuiebre else StockEntrada
                            )
                            Text(
                                text = "Stock mín: ${producto.stockMinimo} un.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Selector de Tipo de Movimiento
            Text(
                text = "Tipo de Movimiento:",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            val tipos = listOf(
                "ENTRADA" to "Entrada (+)",
                "SALIDA" to "Salida (-)",
                "AJUSTE" to "Ajuste Directo",
                "CONTEO" to "Conteo Físico"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tipos.forEach { (tipo, label) ->
                    val seleccionado = state.tipoMovimiento == tipo
                    val chipColor = when (tipo) {
                        "ENTRADA" -> StockEntrada
                        "SALIDA" -> StockSalida
                        "AJUSTE" -> StockAjuste
                        else -> StockConteo
                    }

                    FilterChip(
                        selected = seleccionado,
                        onClick = { movimientoViewModel.onTipoMovimientoChange(tipo, rolActual) },
                        label = { Text(label, fontSize = 13.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            AnimatedVisibility(visible = state.mostrarAlertaSinPermisoAjuste) {
                Column {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text(
                                text = "Ajuste Directo restringido: Su perfil (${rolActual.titulo}) no tiene autorización. Función exclusiva para Bodega o Gerencia.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Campo de Cantidad
            OutlinedTextField(
                value = state.cantidad,
                onValueChange = { movimientoViewModel.onCantidadChange(it) },
                label = {
                    Text(
                        when (state.tipoMovimiento) {
                            "AJUSTE", "CONTEO" -> "Cantidad física contada"
                            "ENTRADA" -> "Cantidad a ingresar"
                            else -> "Cantidad a retirar"
                        }
                    )
                },
                placeholder = { Text("Máx. 5.000 unidades") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = state.errorCantidad != null,
                supportingText = {
                    if (state.errorCantidad != null) {
                        Text(state.errorCantidad!!, color = MaterialTheme.colorScheme.error)
                    } else {
                        Text("Límite máximo por operación: 5.000 unidades")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Observaciones / Motivo obligatorio para Ajustes
            OutlinedTextField(
                value = state.observaciones,
                onValueChange = { movimientoViewModel.onObservacionesChange(it) },
                label = {
                    Text(
                        if (state.tipoMovimiento == "AJUSTE") {
                            "Motivo del Ajuste (Obligatorio, mín. 10 caracteres) *"
                        } else {
                            "Motivo / Observaciones (Opcional)"
                        }
                    )
                },
                placeholder = {
                    Text(
                        if (state.tipoMovimiento == "AJUSTE") {
                            "Ej: Merma por rotura en góndola o daño de embalaje"
                        } else {
                            "Detalles adicionales del movimiento"
                        }
                    )
                },
                isError = state.errorObservaciones != null,
                supportingText = {
                    if (state.errorObservaciones != null) {
                        Text(state.errorObservaciones!!, color = MaterialTheme.colorScheme.error)
                    } else if (state.tipoMovimiento == "AJUSTE") {
                        Text("Exigido por auditoría para justificar discrepancia de stock")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            Spacer(modifier = Modifier.height(24.dp))

            if (state.esCargando) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            } else {
                BotonAccion(
                    texto = "Confirmar y Guardar Movimiento",
                    onClick = {
                        movimientoViewModel.registrarMovimiento(
                            operadorId = operadorActual,
                            rol = rolActual
                        )
                    },
                    icono = Icons.Filled.Save
                )
            }
        }
    }
}
