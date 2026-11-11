package com.bexai.inventario.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bexai.inventario.navigation.Destinos
import com.bexai.inventario.ui.components.BotonAccion
import com.bexai.inventario.ui.components.FichaProducto
import com.bexai.inventario.ui.theme.StockEntrada
import com.bexai.inventario.viewmodel.ScannerViewModel
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EscaneoScreen(
    navController: NavController,
    scannerViewModel: ScannerViewModel = viewModel()
) {
    val state by scannerViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Configuración del Google Play Services Code Scanner
    val scannerOptions = remember {
        GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_QR_CODE
            )
            .enableAutoZoom()
            .build()
    }
    val barcodeScanner = remember { GmsBarcodeScanning.getClient(context, scannerOptions) }

    fun iniciarEscaneoConGoogleCodeScanner() {
        barcodeScanner.startScan()
            .addOnSuccessListener { barcode ->
                val codigoLeido = barcode.rawValue
                if (!codigoLeido.isNullOrBlank()) {
                    scannerViewModel.onCodigoChange(codigoLeido)
                    scannerViewModel.buscarProducto()
                    Toast.makeText(context, "Código escaneado: $codigoLeido", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnCanceledListener {
                Toast.makeText(context, "Escaneo cancelado", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(
                    context,
                    "En emulador sin Play Services use el simulador de códigos inferior: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Escaneo de Códigos") },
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
                .padding(16.dp)
        ) {
            // Tarjeta principal para activar Google Code Scanner
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E2C)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = "Escáner Óptico",
                            tint = Color.White,
                            modifier = Modifier.size(50.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Lector Oficial Google Code Scanner",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "EAN-13 • EAN-8 • Code 128 • QR (Sin permisos de cámara)",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { iniciarEscaneoConGoogleCodeScanner() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Abrir Lector con Cámara", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Ingreso / confirmación manual de código
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = state.codigoIngresado,
                    onValueChange = { scannerViewModel.onCodigoChange(it) },
                    label = { Text("Código de barras (EAN-13)") },
                    leadingIcon = { Icon(Icons.Filled.QrCode, contentDescription = null) },
                    isError = state.mensajeError != null,
                    supportingText = { state.mensajeError?.let { Text(it) } },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { scannerViewModel.buscarProducto() },
                    modifier = Modifier.height(56.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = "Buscar")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Producto Identificado
            if (state.esBuscando) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (state.productoEncontrado != null) {
                val prod = state.productoEncontrado!!
                Text(
                    text = "✓ Producto Identificado en Inventario:",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = StockEntrada,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                FichaProducto(
                    producto = prod,
                    onClick = {
                        navController.navigate(
                            Destinos.RegistroMovimiento.crearRuta(prod.id, prod.tiendaId)
                        )
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                BotonAccion(
                    texto = "Registrar Entrada / Salida / Conteo Físico",
                    onClick = {
                        navController.navigate(
                            Destinos.RegistroMovimiento.crearRuta(prod.id, prod.tiendaId)
                        )
                    },
                    icono = Icons.Filled.CheckCircle
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Simulador de códigos de barra para pruebas en emulador
            Text(
                text = "Simulador de Códigos de Prueba (EAN-13):",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(scannerViewModel.codigosDePrueba) { (codigo, nombre) ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable { scannerViewModel.seleccionarCodigoPrueba(codigo) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = nombre, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(text = codigo, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(text = "Simular ➔", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
