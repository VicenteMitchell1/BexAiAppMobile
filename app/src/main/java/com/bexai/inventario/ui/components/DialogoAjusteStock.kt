package com.bexai.inventario.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun DialogoAjusteStock(
    nombreProducto: String,
    stockActual: Int,
    onConfirmar: (nuevaCantidad: Int, observaciones: String) -> Unit,
    onDismiss: () -> Unit
) {
    var cantidad by remember { mutableStateOf("") }
    var observaciones by remember { mutableStateOf("") }
    var errorCantidad by remember { mutableStateOf<String?>(null) }
    var errorObservaciones by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Ajuste de Stock",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = nombreProducto,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Stock actual en sistema: $stockActual un.",
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = cantidad,
                    onValueChange = {
                        cantidad = it
                        errorCantidad = null
                    },
                    label = { Text("Nueva cantidad física contada") },
                    placeholder = { Text("Máx. 5.000 un.") },
                    isError = errorCantidad != null,
                    supportingText = { errorCantidad?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = observaciones,
                    onValueChange = {
                        observaciones = it
                        errorObservaciones = null
                    },
                    label = { Text("Motivo del ajuste (mín. 10 car.) *") },
                    placeholder = { Text("Ej: Daño en transporte / Merma autorizada") },
                    isError = errorObservaciones != null,
                    supportingText = { errorObservaciones?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cantidadInt = cantidad.toIntOrNull()
                    if (cantidadInt == null || cantidadInt < 0) {
                        errorCantidad = "Ingrese una cantidad válida (≥ 0)"
                    } else if (cantidadInt > 5000) {
                        errorCantidad = "La cantidad excede el límite permitido (máx. 5.000 un.)"
                    } else if (observaciones.trim().length < 10) {
                        errorObservaciones = "El ajuste exige justificar el motivo (mín. 10 caracteres)"
                    } else {
                        onConfirmar(cantidadInt, observaciones)
                    }
                }
            ) {
                Text("Confirmar Ajuste", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
