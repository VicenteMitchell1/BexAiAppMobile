package com.bexai.inventario.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.ui.theme.AlertaQuiebre
import com.bexai.inventario.ui.theme.AlertaQuiebreFondo
import com.bexai.inventario.ui.theme.StockEntrada

@Composable
fun FichaProducto(
    producto: ProductoEntity,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onEditar: (() -> Unit)? = null,
    onEliminar: (() -> Unit)? = null
) {
    val esQuiebre = producto.stockActual <= producto.stockMinimo
    val cardColors = if (esQuiebre) {
        CardDefaults.cardColors(containerColor = AlertaQuiebreFondo)
    } else {
        CardDefaults.cardColors()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = cardColors,
        onClick = { onClick?.invoke() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (esQuiebre) Icons.Filled.Warning else Icons.Filled.Inventory2,
                contentDescription = if (esQuiebre) "Quiebre de stock" else "Producto",
                tint = if (esQuiebre) AlertaQuiebre else StockEntrada,
                modifier = Modifier.size(36.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = producto.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Código: ${producto.codigoInterno} • $${String.format("%,.0f", producto.precio)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = producto.categoria,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${producto.stockActual}",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (esQuiebre) AlertaQuiebre else StockEntrada
                )
                Text(
                    text = "stock",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (esQuiebre) {
                    Text(
                        text = "Mín: ${producto.stockMinimo}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AlertaQuiebre,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (onEditar != null || onEliminar != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    onEditar?.let {
                        IconButton(onClick = it, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Editar producto",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    onEliminar?.let {
                        IconButton(onClick = it, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Eliminar producto",
                                tint = AlertaQuiebre,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
