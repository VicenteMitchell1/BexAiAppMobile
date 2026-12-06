package com.bexai.inventario.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bexai.inventario.navigation.Destinos
import com.bexai.inventario.ui.components.TarjetaAlerta
import com.bexai.inventario.ui.theme.AlertaQuiebre
import com.bexai.inventario.ui.theme.AlertaQuiebreFondo
import com.bexai.inventario.ui.theme.StockEntrada
import com.bexai.inventario.viewmodel.AlertasViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertasQuiebreScreen(
    navController: NavController,
    alertasViewModel: AlertasViewModel = viewModel()
) {
    val state by alertasViewModel.uiState.collectAsStateWithLifecycle()
    val alertas by alertasViewModel.alertasVisibles.collectAsStateWithLifecycle()
    val quiebres by alertasViewModel.productosConQuiebre.collectAsStateWithLifecycle()
    val tiendas by alertasViewModel.tiendas.collectAsStateWithLifecycle()
    val mapaTiendas = tiendas.associateBy { it.id }
    val context = LocalContext.current

    LaunchedEffect(state.mensajeExito, state.mensajeError) {
        state.mensajeExito?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            alertasViewModel.limpiarMensajes()
        }
        state.mensajeError?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            alertasViewModel.limpiarMensajes()
        }
    }

    if (state.formAlerta.visible) {
        val form = state.formAlerta
        AlertDialog(
            onDismissRequest = { alertasViewModel.cerrarDialogoAlerta() },
            title = { Text("Nueva Alerta de Quiebre", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = form.nombreProducto,
                        onValueChange = { alertasViewModel.onNombreProductoChange(it) },
                        label = { Text("Nombre del producto *") },
                        isError = form.errorNombreProducto != null,
                        supportingText = { form.errorNombreProducto?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = form.productoId,
                            onValueChange = { alertasViewModel.onProductoIdChange(it) },
                            label = { Text("ID Producto *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = form.errorProductoId != null,
                            supportingText = { form.errorProductoId?.let { Text(it) } },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = form.tiendaId,
                            onValueChange = { alertasViewModel.onTiendaIdChange(it) },
                            label = { Text("ID Tienda *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = form.errorTiendaId != null,
                            supportingText = { form.errorTiendaId?.let { Text(it) } },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = form.stockActual,
                            onValueChange = { alertasViewModel.onStockActualChange(it) },
                            label = { Text("Stock Actual *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = form.errorStockActual != null,
                            supportingText = { form.errorStockActual?.let { Text(it) } },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = form.stockMinimo,
                            onValueChange = { alertasViewModel.onStockMinimoChange(it) },
                            label = { Text("Stock Mínimo *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = form.errorStockMinimo != null,
                            supportingText = { form.errorStockMinimo?.let { Text(it) } },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { alertasViewModel.crearAlerta() }) {
                    Text("Registrar Alerta")
                }
            },
            dismissButton = {
                TextButton(onClick = { alertasViewModel.cerrarDialogoAlerta() }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Alertas de Quiebre de Stock") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { alertasViewModel.refrescarAlertas() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refrescar")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { alertasViewModel.abrirDialogoCrearAlerta() }) {
                Icon(Icons.Filled.Add, contentDescription = "Nueva Alerta")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .animateContentSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.soloActivas,
                    onClick = { alertasViewModel.toggleSoloActivas(true) },
                    label = { Text("Activas") }
                )
                FilterChip(
                    selected = !state.soloActivas,
                    onClick = { alertasViewModel.toggleSoloActivas(false) },
                    label = { Text("Todas (incl. resueltas)") }
                )
            }

            if (alertas.isEmpty() && quiebres.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = StockEntrada,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        Text(
                            text = "No hay quiebres de stock activos",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = StockEntrada
                        )
                        Text(
                            text = "Todos los productos cumplen los niveles de seguridad.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    if (alertas.isNotEmpty()) {
                        item {
                            Text(
                                text = "Alertas del Microservicio (${alertas.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = AlertaQuiebre,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }

                        items(alertas, key = { "alerta_${it.id}" }) { alerta ->
                            val tiendaNombre = mapaTiendas[alerta.tiendaId]?.nombre ?: "Tienda #${alerta.tiendaId}"
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (alerta.resuelta) MaterialTheme.colorScheme.surfaceVariant else AlertaQuiebreFondo
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (alerta.resuelta) Icons.Filled.CheckCircle else Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        tint = if (alerta.resuelta) StockEntrada else AlertaQuiebre
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = alerta.nombreProducto,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Stock: ${alerta.stockActual} / Mín: ${alerta.stockMinimo} • $tiendaNombre",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = if (alerta.resuelta) "Estado: RESUELTA" else "Estado: ACTIVA",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (alerta.resuelta) StockEntrada else AlertaQuiebre,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    IconButton(
                                        onClick = { alertasViewModel.cambiarEstadoResuelta(alerta, !alerta.resuelta) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DoneAll,
                                            contentDescription = if (alerta.resuelta) "Reabrir alerta" else "Resolver alerta",
                                            tint = if (alerta.resuelta) MaterialTheme.colorScheme.primary else StockEntrada
                                        )
                                    }
                                    IconButton(onClick = { alertasViewModel.eliminarAlerta(alerta) }) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Eliminar alerta",
                                            tint = AlertaQuiebre
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (quiebres.isNotEmpty()) {
                        item {
                            Text(
                                text = "Productos en Quiebre en Catálogo (${quiebres.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = AlertaQuiebre,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }

                        items(quiebres, key = { "prod_${it.id}" }) { producto ->
                            val tiendaNombre = mapaTiendas[producto.tiendaId]?.nombre ?: "Tienda #${producto.tiendaId}"
                            TarjetaAlerta(
                                producto = producto,
                                nombreTienda = tiendaNombre,
                                modifier = Modifier.clickable {
                                    navController.navigate(
                                        Destinos.RegistroMovimiento.crearRuta(producto.id, producto.tiendaId)
                                    )
                                }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(72.dp))
                    }
                }
            }
        }
    }
}
