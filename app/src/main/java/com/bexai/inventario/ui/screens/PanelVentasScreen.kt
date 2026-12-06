package com.bexai.inventario.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.bexai.inventario.navigation.Destinos

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelVentasScreen(navController: NavController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Atención y Consultas de Tienda") },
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
            Text(
                text = "Funciones para Personal de Tienda / Ventas:",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OpcionMenuCard(
                titulo = "Consulta de Stock para Clientes",
                descripcion = "Búsqueda rápida por nombre o código en todas las sucursales y bodegas",
                icono = Icons.Filled.Search,
                colorIcono = MaterialTheme.colorScheme.primary,
                onClick = { navController.navigate(Destinos.ConsultaCliente.ruta) }
            )

            OpcionMenuCard(
                titulo = "Escanear Producto",
                descripcion = "Verificar precio y disponibilidad inmediata mediante código de barras",
                icono = Icons.Filled.QrCodeScanner,
                colorIcono = MaterialTheme.colorScheme.secondary,
                onClick = { navController.navigate(Destinos.Escaneo.ruta) }
            )

            OpcionMenuCard(
                titulo = "Mapa de Sucursales y Bodegas",
                descripcion = "Revisar sucursales cercanas para derivación de compras",
                icono = Icons.Filled.Map,
                colorIcono = MaterialTheme.colorScheme.tertiary,
                onClick = { navController.navigate(Destinos.MapaTiendas.ruta) }
            )
        }
    }
}
