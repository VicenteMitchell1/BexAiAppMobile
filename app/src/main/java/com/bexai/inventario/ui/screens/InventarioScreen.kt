package com.bexai.inventario.ui.screens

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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bexai.inventario.navigation.Destinos
import com.bexai.inventario.ui.components.FichaProducto
import com.bexai.inventario.viewmodel.InventarioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventarioScreen(
    navController: NavController,
    inventarioViewModel: InventarioViewModel = viewModel()
) {
    val uiState by inventarioViewModel.uiState.collectAsStateWithLifecycle()
    val todosProductos by inventarioViewModel.todosLosProductos.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Filtrar por tienda activa y por término de búsqueda
    val productosFiltrados = todosProductos.filter { p ->
        val coincideTienda = if (uiState.tiendaActivaId > 0) p.tiendaId == uiState.tiendaActivaId else true
        val coincideBusqueda = if (uiState.busqueda.isBlank()) true else {
            p.nombre.contains(uiState.busqueda, ignoreCase = true) ||
            p.codigoInterno.contains(uiState.busqueda, ignoreCase = true) ||
            p.codigoBarras.contains(uiState.busqueda, ignoreCase = true) ||
            p.categoria.contains(uiState.busqueda, ignoreCase = true)
        }
        coincideTienda && coincideBusqueda
    }

    LaunchedEffect(uiState.mensajeExito, uiState.mensajeError) {
        uiState.mensajeExito?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            inventarioViewModel.limpiarMensajes()
        }
        uiState.mensajeError?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            inventarioViewModel.limpiarMensajes()
        }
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
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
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
                onClick = { navController.navigate(Destinos.Escaneo.ruta) }
            ) {
                Icon(Icons.Filled.QrCodeScanner, contentDescription = "Escanear")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Buscador
            OutlinedTextField(
                value = uiState.busqueda,
                onValueChange = { inventarioViewModel.onBusquedaChange(it) },
                label = { Text("Buscar por nombre, código o categoría...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.busqueda.isNotBlank()) {
                        IconButton(onClick = { inventarioViewModel.onBusquedaChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Limpiar")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                singleLine = true
            )

            if (uiState.esCargando) {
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
                            }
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
