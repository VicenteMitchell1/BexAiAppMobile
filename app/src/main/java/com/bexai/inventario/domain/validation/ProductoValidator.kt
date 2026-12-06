package com.bexai.inventario.domain.validation

import com.bexai.inventario.data.local.entity.ProductoEntity

data class ProductoValidationResult(
    val esValido: Boolean,
    val precioNumerico: Double? = null,
    val stockActualNumerico: Int? = null,
    val stockMinimoNumerico: Int? = null,
    val errorCodigoBarras: String? = null,
    val errorCodigoInterno: String? = null,
    val errorNombre: String? = null,
    val errorCategoria: String? = null,
    val errorPrecio: String? = null,
    val errorStockActual: String? = null,
    val errorStockMinimo: String? = null,
    val errorTienda: String? = null
)

object ProductoValidator {

    fun validar(
        codigoBarras: String,
        codigoInterno: String,
        nombre: String,
        categoria: String,
        precioTexto: String,
        stockActualTexto: String,
        stockMinimoTexto: String,
        tiendaId: Int
    ): ProductoValidationResult {
        val cb = codigoBarras.trim()
        val ci = codigoInterno.trim()
        val nom = nombre.trim()
        val cat = categoria.trim()

        val errCb = when {
            cb.isBlank() -> "El código de barras es obligatorio"
            cb.length < 4 || cb.length > 50 -> "Debe tener entre 4 y 50 caracteres"
            else -> null
        }

        val errCi = when {
            ci.isBlank() -> "El código interno es obligatorio"
            ci.length < 2 || ci.length > 50 -> "Debe tener entre 2 y 50 caracteres"
            else -> null
        }

        val errNom = when {
            nom.isBlank() -> "El nombre del producto es obligatorio"
            nom.length < 3 || nom.length > 180 -> "Debe tener entre 3 y 180 caracteres"
            else -> null
        }

        val errCat = if (cat.isBlank()) "La categoría es obligatoria" else null

        val precio = precioTexto.trim().replace(",", ".").toDoubleOrNull()
        val errPrecio = when {
            precio == null -> "Ingrese un precio válido"
            precio <= 0.0 -> "El precio debe ser mayor a 0"
            else -> null
        }

        val stockActual = stockActualTexto.trim().toIntOrNull()
        val errStockActual = when {
            stockActual == null -> "Ingrese un stock actual numérico"
            stockActual < 0 -> "El stock actual no puede ser negativo"
            else -> null
        }

        val stockMinimo = stockMinimoTexto.trim().toIntOrNull()
        val errStockMinimo = when {
            stockMinimo == null -> "Ingrese un stock mínimo numérico"
            stockMinimo < 0 -> "El stock mínimo no puede ser negativo"
            else -> null
        }

        val errTienda = if (tiendaId <= 0) "Seleccione una tienda válida" else null

        val esValido = listOf(
            errCb, errCi, errNom, errCat, errPrecio, errStockActual, errStockMinimo, errTienda
        ).all { it == null }

        return ProductoValidationResult(
            esValido = esValido,
            precioNumerico = precio,
            stockActualNumerico = stockActual,
            stockMinimoNumerico = stockMinimo,
            errorCodigoBarras = errCb,
            errorCodigoInterno = errCi,
            errorNombre = errNom,
            errorCategoria = errCat,
            errorPrecio = errPrecio,
            errorStockActual = errStockActual,
            errorStockMinimo = errStockMinimo,
            errorTienda = errTienda
        )
    }

    fun filtrarProductos(
        productos: List<ProductoEntity>,
        tiendaId: Int,
        busqueda: String
    ): List<ProductoEntity> {
        val query = busqueda.trim()
        return productos.filter { p ->
            val coincideTienda = if (tiendaId > 0) p.tiendaId == tiendaId else true
            val coincideBusqueda = if (query.isBlank()) true else {
                p.nombre.contains(query, ignoreCase = true) ||
                    p.codigoInterno.contains(query, ignoreCase = true) ||
                    p.codigoBarras.contains(query, ignoreCase = true) ||
                    p.categoria.contains(query, ignoreCase = true)
            }
            coincideTienda && coincideBusqueda
        }
    }
}
