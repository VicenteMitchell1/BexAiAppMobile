package com.bexai.inventario.ui.screens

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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bexai.inventario.navigation.Destinos
import com.bexai.inventario.ui.components.EstadoServidorBanner
import com.bexai.inventario.ui.components.ServerConfigDialog
import com.bexai.inventario.ui.theme.AlertaQuiebre
import com.bexai.inventario.ui.theme.StockEntrada
import com.bexai.inventario.viewmodel.GerencialViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelGerencialScreen(
    navController: NavController,
    gerencialViewModel: GerencialViewModel = viewModel()
) {
    val productos by gerencialViewModel.todosLosProductos.collectAsStateWithLifecycle()
    val quiebres by gerencialViewModel.productosConQuiebre.collectAsStateWithLifecycle()
    val movimientos by gerencialViewModel.movimientosRecientes.collectAsStateWithLifecycle()
    val serverConfig by gerencialViewModel.serverConfig.collectAsStateWithLifecycle()
    var mostrarConfigServidor by remember { mutableStateOf(false) }

    if (mostrarConfigServidor) {
        ServerConfigDialog(onDismiss = { mostrarConfigServidor = false })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tablero Gerencial BexAI") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { gerencialViewModel.refrescarAhora() }) {
                        Icon(Icons.Filled.Sync, contentDescription = "Sincronizar")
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            EstadoServidorBanner(
                config = serverConfig,
                onClickConfigurar = { mostrarConfigServidor = true }
            )

            Text(
                text = "Resumen Ejecutivo de Existencias Multi-Tienda",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Tarjetas KPI
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiCard(
                    titulo = "Catálogo",
                    valor = "${productos.size}",
                    subtitulo = "Productos",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    titulo = "Quiebres",
                    valor = "${quiebres.size}",
                    subtitulo = "En Alerta",
                    color = AlertaQuiebre,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    titulo = "Movimientos",
                    valor = "${movimientos.size}",
                    subtitulo = "Auditados",
                    color = StockEntrada,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Módulos de Gestión y Control:",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            OpcionMenuCard(
                titulo = "Alertas de Quiebre Críticas",
                descripcion = "Ver el detalle de existencias por debajo del stock de seguridad",
                icono = Icons.Filled.Warning,
                colorIcono = AlertaQuiebre,
                onClick = { navController.navigate(Destinos.AlertasQuiebre.ruta) }
            )

            OpcionMenuCard(
                titulo = "Trazabilidad y Auditoría",
                descripcion = "Historial completo de ajustes, movimientos y operadores",
                icono = Icons.Filled.History,
                colorIcono = MaterialTheme.colorScheme.secondary,
                onClick = { navController.navigate(Destinos.HistorialAuditoria.ruta) }
            )

            OpcionMenuCard(
                titulo = "Exportación de Reportes",
                descripcion = "Generación de informe CSV/Excel consolidado",
                icono = Icons.Filled.FileDownload,
                colorIcono = StockEntrada,
                onClick = { navController.navigate(Destinos.ExportarReporte.ruta) }
            )

            OpcionMenuCard(
                titulo = "Mapa de Red Comercial",
                descripcion = "Distribución geográfica de tiendas, sucursales y bodegas",
                icono = Icons.Filled.Map,
                colorIcono = MaterialTheme.colorScheme.tertiary,
                onClick = { navController.navigate(Destinos.MapaTiendas.ruta) }
            )
        }
    }
}

@Composable
fun KpiCard(
    titulo: String,
    valor: String,
    subtitulo: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = titulo, style = MaterialTheme.typography.bodySmall)
            Text(
                text = valor,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = subtitulo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
