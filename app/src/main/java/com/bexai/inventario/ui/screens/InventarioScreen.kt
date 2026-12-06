package com.bexai.inventario.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bexai.inventario.data.model.SesionUsuario
import com.bexai.inventario.navigation.Destinos
import com.bexai.inventario.ui.components.EstadoServidorBanner
import com.bexai.inventario.ui.components.FichaProducto
import com.bexai.inventario.ui.components.ProductoFormDialog
import com.bexai.inventario.ui.components.ServerConfigDialog
import com.bexai.inventario.ui.theme.AlertaQuiebre
import com.bexai.inventario.viewmodel.InventarioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventarioScreen(
    navController: NavController,
    inventarioViewModel: InventarioViewModel = viewModel()
) {
    val uiState by inventarioViewModel.uiState.collectAsStateWithLifecycle()
    val productosFiltrados by inventarioViewModel.productosFiltrados.collectAsStateWithLifecycle()
    val tiendas by inventarioViewModel.tiendas.collectAsStateWithLifecycle()
    val serverConfig by inventarioViewModel.serverConfig.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var mostrarConfigServidor by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (SesionUsuario.tiendaId > 0) {
            inventarioViewModel.setTiendaActiva(SesionUsuario.tiendaId, SesionUsuario.tiendaNombre)
        }
    }

    LaunchedEffect(uiState.mensajeExito, uiState.mensajeError) {
        uiState.mensajeExito?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            inventarioViewModel.limpiarMensajes()
        }
        uiState.mensajeError?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            inventarioViewModel.limpiarMensajes()
        }
    }

    if (mostrarConfigServidor) {
        ServerConfigDialog(onDismiss = { mostrarConfigServidor = false })
    }

    if (uiState.formProducto.visible) {
        ProductoFormDialog(
            form = uiState.formProducto,
            tiendas = tiendas,
            onCodigoBarrasChange = { inventarioViewModel.onFormCodigoBarrasChange(it) },
            onCodigoInternoChange = { inventarioViewModel.onFormCodigoInternoChange(it) },
            onNombreChange = { inventarioViewModel.onFormNombreChange(it) },
            onCategoriaChange = { inventarioViewModel.onFormCategoriaChange(it) },
            onDescripcionChange = { inventarioViewModel.onFormDescripcionChange(it) },
            onPrecioChange = { inventarioViewModel.onFormPrecioChange(it) },
            onStockActualChange = { inventarioViewModel.onFormStockActualChange(it) },
            onStockMinimoChange = { inventarioViewModel.onFormStockMinimoChange(it) },
            onTiendaIdChange = { inventarioViewModel.onFormTiendaIdChange(it) },
            onGuardar = { inventarioViewModel.guardarProducto() },
            onDismiss = { inventarioViewModel.cerrarDialogoProducto() }
        )
    }

    uiState.productoPendienteEliminar?.let { producto ->
        AlertDialog(
            onDismissRequest = { inventarioViewModel.cancelarEliminarProducto() },
            title = { Text("Eliminar Producto", fontWeight = FontWeight.Bold) },
            text = { Text("¿Desea eliminar \"${producto.nombre}\" (${producto.codigoInterno}) del catálogo?") },
            confirmButton = {
                TextButton(onClick = { inventarioViewModel.confirmarEliminarProducto() }) {
                    Text("Eliminar", color = AlertaQuiebre, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { inventarioViewModel.cancelarEliminarProducto() }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Catálogo e Inventario")
                        if (uiState.tiendaActivaNombre.isNotBlank()) {
                            Text(
                                text = uiState.tiendaActivaNombre,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate(Destinos.Escaneo.ruta) }) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = "Escanear")
                    }
                    IconButton(
                        onClick = {
                            if (uiState.tiendaActivaId > 0) {
                                inventarioViewModel.sincronizarProductos(uiState.tiendaActivaId)
                            } else {
                                inventarioViewModel.sincronizarTiendas()
                            }
                        }
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = "Sincronizar API")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { inventarioViewModel.abrirDialogoCrearProducto() }
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Nuevo Producto")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .animateContentSize()
        ) {
            EstadoServidorBanner(
                config = serverConfig,
                onClickConfigurar = { mostrarConfigServidor = true },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )

            OutlinedTextField(
                value = uiState.busqueda,
                onValueChange = { inventarioViewModel.onBusquedaChange(it) },
                label = { Text("Buscar por nombre, código o categoría...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    AnimatedVisibility(visible = uiState.busqueda.isNotBlank()) {
                        IconButton(onClick = { inventarioViewModel.onBusquedaChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Limpiar")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                singleLine = true
            )

            if (uiState.esCargando && productosFiltrados.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (productosFiltrados.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No se encontraron productos coincidentes.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(productosFiltrados, key = { it.id }) { producto ->
                        FichaProducto(
                            producto = producto,
                            onClick = {
                                navController.navigate(
                                    Destinos.RegistroMovimiento.crearRuta(producto.id, producto.tiendaId)
                                )
                            },
                            onEditar = { inventarioViewModel.abrirDialogoEditarProducto(producto) },
                            onEliminar = { inventarioViewModel.solicitarEliminarProducto(producto) }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(72.dp))
                    }
                }
            }
        }
    }
}
