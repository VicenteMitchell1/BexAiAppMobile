package com.bexai.inventario.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bexai.inventario.data.local.entity.TiendaEntity
import com.bexai.inventario.viewmodel.ProductoFormState

@Composable
fun ProductoFormDialog(
    form: ProductoFormState,
    tiendas: List<TiendaEntity>,
    onCodigoBarrasChange: (String) -> Unit,
    onCodigoInternoChange: (String) -> Unit,
    onNombreChange: (String) -> Unit,
    onCategoriaChange: (String) -> Unit,
    onDescripcionChange: (String) -> Unit,
    onPrecioChange: (String) -> Unit,
    onStockActualChange: (String) -> Unit,
    onStockMinimoChange: (String) -> Unit,
    onTiendaIdChange: (Int) -> Unit,
    onGuardar: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (form.esEdicion) "Editar Producto" else "Nuevo Producto",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = form.nombre,
                    onValueChange = onNombreChange,
                    label = { Text("Nombre del producto *") },
                    isError = form.errorNombre != null,
                    supportingText = { form.errorNombre?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = form.codigoInterno,
                        onValueChange = onCodigoInternoChange,
                        label = { Text("Cód. Interno *") },
                        isError = form.errorCodigoInterno != null,
                        supportingText = { form.errorCodigoInterno?.let { Text(it) } },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = form.codigoBarras,
                        onValueChange = onCodigoBarrasChange,
                        label = { Text("Cód. Barras *") },
                        isError = form.errorCodigoBarras != null,
                        supportingText = { form.errorCodigoBarras?.let { Text(it) } },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = form.categoria,
                        onValueChange = onCategoriaChange,
                        label = { Text("Categoría *") },
                        isError = form.errorCategoria != null,
                        supportingText = { form.errorCategoria?.let { Text(it) } },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = form.precio,
                        onValueChange = onPrecioChange,
                        label = { Text("Precio *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = form.errorPrecio != null,
                        supportingText = { form.errorPrecio?.let { Text(it) } },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = form.stockActual,
                        onValueChange = onStockActualChange,
                        label = { Text("Stock Actual *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = form.errorStockActual != null,
                        supportingText = { form.errorStockActual?.let { Text(it) } },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = form.stockMinimo,
                        onValueChange = onStockMinimoChange,
                        label = { Text("Stock Mínimo *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = form.errorStockMinimo != null,
                        supportingText = { form.errorStockMinimo?.let { Text(it) } },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = form.descripcion,
                    onValueChange = onDescripcionChange,
                    label = { Text("Descripción (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )

                if (tiendas.isNotEmpty()) {
                    Text("Sucursal / Bodega:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        tiendas.forEach { tienda ->
                            FilterChip(
                                selected = form.tiendaId == tienda.id,
                                onClick = { onTiendaIdChange(tienda.id) },
                                label = { Text("${tienda.nombre} (${tienda.tipo})", fontSize = 12.sp) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                form.errorTienda?.let { Text(it) }
            }
        },
        confirmButton = {
            Button(onClick = onGuardar) {
                Text(if (form.esEdicion) "Guardar Cambios" else "Crear Producto")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
