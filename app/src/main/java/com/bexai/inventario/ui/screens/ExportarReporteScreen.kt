package com.bexai.inventario.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bexai.inventario.ui.components.BotonAccion
import com.bexai.inventario.ui.theme.StockEntrada
import com.bexai.inventario.viewmodel.GerencialViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportarReporteScreen(
    navController: NavController,
    gerencialViewModel: GerencialViewModel = viewModel()
) {
    val state by gerencialViewModel.uiState.collectAsStateWithLifecycle()
    val productos by gerencialViewModel.todosLosProductos.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.mensajeError) {
        state.mensajeError?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            gerencialViewModel.limpiarMensajes()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Exportación de Reportes") },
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
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Generación de Informe Consolidado BexAI (CSV / Excel)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Exportación segura mediante MediaStore a la carpeta Downloads del dispositivo.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.TableChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.padding(start = 8.dp))
                        Text(
                            text = "Estructura del Informe a Generar:",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "• Total de registros a exportar: ${productos.size} productos")
                    Text(text = "• Formato de salida: CSV UTF-8 compatible con Microsoft Excel")
                    Text(text = "• Columnas: ID, Código Barras, Código Interno, Nombre, Categoría, Precio, Stock Actual, Stock Mínimo, Tienda ID")
                    Text(text = "• Destino: Carpeta pública Downloads del dispositivo")
                }
            }

            Crossfade(targetState = state.esCargando, label = "exportar_loading") { cargando ->
                if (cargando) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                } else {
                    BotonAccion(
                        texto = "Generar y Descargar Reporte CSV",
                        onClick = { gerencialViewModel.exportarReporteCSV() },
                        icono = Icons.Filled.FileDownload,
                        colorFondo = StockEntrada
                    )
                }
            }

            // Diálogo de éxito al exportar
            if (state.rutaArchivoExportado != null) {
                AlertDialog(
                    onDismissRequest = { gerencialViewModel.limpiarMensajes() },
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = StockEntrada
                        )
                    },
                    title = { Text("Reporte Generado con Éxito") },
                    text = {
                        Column {
                            Text(text = "El archivo consolidado ha sido guardado en:")
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = state.rutaArchivoExportado!!,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { gerencialViewModel.limpiarMensajes() }) {
                            Text("Aceptar")
                        }
                    }
                )
            }
        }
    }
}
