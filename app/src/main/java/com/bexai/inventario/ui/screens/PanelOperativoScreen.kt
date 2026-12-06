package com.bexai.inventario.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCodeScanner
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.bexai.inventario.data.remote.ServerConfig
import com.bexai.inventario.navigation.Destinos
import com.bexai.inventario.ui.components.EstadoServidorBanner
import com.bexai.inventario.ui.components.ServerConfigDialog
import com.bexai.inventario.ui.theme.AlertaQuiebre
import com.bexai.inventario.ui.theme.StockEntrada

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelOperativoScreen(navController: NavController) {
    val serverConfig by ServerConfig.state.collectAsStateWithLifecycle()
    var mostrarConfigServidor by remember { mutableStateOf(false) }

    if (mostrarConfigServidor) {
        ServerConfigDialog(onDismiss = { mostrarConfigServidor = false })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Operaciones de Terreno")
                        Text(
                            text = "${com.bexai.inventario.data.model.SesionUsuario.operadorId} • ${com.bexai.inventario.data.model.SesionUsuario.rolActual.titulo}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate(Destinos.PerfilUsuario.ruta) }) {
                        Icon(Icons.Filled.AccountCircle, contentDescription = "Mi Perfil")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            EstadoServidorBanner(
                config = serverConfig,
                onClickConfigurar = { mostrarConfigServidor = true }
            )

            Text(
                text = "Seleccione una función operativa:",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OpcionMenuCard(
                titulo = "Escanear Código de Barras",
                descripcion = "Captura con cámara o selector de códigos de prueba",
                icono = Icons.Filled.QrCodeScanner,
                colorIcono = MaterialTheme.colorScheme.primary,
                onClick = { navController.navigate(Destinos.Escaneo.ruta) }
            )

            OpcionMenuCard(
                titulo = "Consultar Catálogo e Inventario",
                descripcion = "Listado completo con búsqueda y stock en tiempo real",
                icono = Icons.Filled.Inventory2,
                colorIcono = StockEntrada,
                onClick = { navController.navigate(Destinos.Inventario.ruta) }
            )

            OpcionMenuCard(
                titulo = "Alertas de Quiebre de Stock",
                descripcion = "Productos con existencia igual o inferior al stock mínimo",
                icono = Icons.Filled.Warning,
                colorIcono = AlertaQuiebre,
                onClick = { navController.navigate(Destinos.AlertasQuiebre.ruta) }
            )

            OpcionMenuCard(
                titulo = "Historial de Movimientos",
                descripcion = "Trazabilidad de entradas, salidas, ajustes y conteos",
                icono = Icons.AutoMirrored.Filled.CompareArrows,
                colorIcono = MaterialTheme.colorScheme.secondary,
                onClick = { navController.navigate(Destinos.HistorialAuditoria.ruta) }
            )
        }
    }
}

@Composable
fun OpcionMenuCard(
    titulo: String,
    descripcion: String,
    icono: ImageVector,
    colorIcono: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = colorIcono,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = descripcion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
