package com.bexai.inventario.domain.validation

import com.bexai.inventario.data.remote.ModoConexion

data class AlertaValidationResult(
    val esValido: Boolean,
    val productoId: Int? = null,
    val tiendaId: Int? = null,
    val stockActual: Int? = null,
    val stockMinimo: Int? = null,
    val errorProductoId: String? = null,
    val errorNombreProducto: String? = null,
    val errorTiendaId: String? = null,
    val errorStockActual: String? = null,
    val errorStockMinimo: String? = null
)

object AlertaValidator {

    fun validar(
        productoIdTexto: String,
        nombreProducto: String,
        tiendaIdTexto: String,
        stockActualTexto: String,
        stockMinimoTexto: String
    ): AlertaValidationResult {
        val prodId = productoIdTexto.trim().toIntOrNull()
        val tiendaId = tiendaIdTexto.trim().toIntOrNull()
        val stockAct = stockActualTexto.trim().toIntOrNull()
        val stockMin = stockMinimoTexto.trim().toIntOrNull()

        val errProd = if (prodId == null || prodId <= 0) "ID de producto válido requerido" else null
        val errNom = if (nombreProducto.trim().length < 3) "Ingrese nombre de producto (mín. 3 car.)" else null
        val errTienda = if (tiendaId == null || tiendaId <= 0) "ID de tienda válido requerido" else null
        val errAct = if (stockAct == null || stockAct < 0) "Stock actual ≥ 0 requerido" else null
        val errMin = if (stockMin == null || stockMin < 0) "Stock mínimo ≥ 0 requerido" else null

        val ok = listOf(errProd, errNom, errTienda, errAct, errMin).all { it == null }
        return AlertaValidationResult(
            esValido = ok,
            productoId = prodId,
            tiendaId = tiendaId,
            stockActual = stockAct,
            stockMinimo = stockMin,
            errorProductoId = errProd,
            errorNombreProducto = errNom,
            errorTiendaId = errTienda,
            errorStockActual = errAct,
            errorStockMinimo = errMin
        )
    }
}

object ServerConfigValidator {

    fun validarUrl(modo: ModoConexion, url: String): String? {
        if (modo == ModoConexion.SOLO_LOCAL_OFFLINE) return null
        val limpia = url.trim()
        if (limpia.isBlank()) {
            return "Ingrese la URL del servidor backend"
        }
        val lower = limpia.lowercase()
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            return "La URL debe comenzar con http:// o https://"
        }
        if (modo == ModoConexion.NUBE_CLOUD && !lower.startsWith("https://")) {
            return "Para nube (Railway / Render / Supabase) se recomienda usar https://"
        }
        val sinProtocolo = limpia.substringAfter("://").substringBefore("/")
        if (sinProtocolo.isBlank() || sinProtocolo.startsWith(":")) {
            return "Ingrese un host o IP válido (ej: 192.168.1.50:8080)"
        }
        return null
    }
}
