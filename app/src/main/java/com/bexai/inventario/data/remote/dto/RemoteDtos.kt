package com.bexai.inventario.data.remote.dto

import com.bexai.inventario.data.local.entity.AlertaEntity
import com.bexai.inventario.data.local.entity.MovimientoEntity
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.local.entity.TiendaEntity

data class TiendaRemoteDto(
    val id: Int? = null,
    val nombre: String = "",
    val tipo: String = "TIENDA",
    val direccion: String = "",
    val latitud: Double = -33.4489,
    val longitud: Double = -70.6693,
    val activa: Boolean = true
) {
    fun toEntity(): TiendaEntity = TiendaEntity(
        id = id ?: 0,
        nombre = nombre,
        tipo = tipo,
        direccion = direccion,
        latitud = latitud,
        longitud = longitud,
        activa = activa
    )

    companion object {
        fun fromEntity(e: TiendaEntity): TiendaRemoteDto = TiendaRemoteDto(
            id = if (e.id > 0) e.id else null,
            nombre = e.nombre,
            tipo = e.tipo,
            direccion = e.direccion,
            latitud = e.latitud,
            longitud = e.longitud,
            activa = e.activa
        )
    }
}

data class ProductoRemoteDto(
    val id: Int? = null,
    val codigoBarras: String = "",
    val codigoInterno: String = "",
    val nombre: String = "",
    val categoria: String = "",
    val descripcion: String = "",
    val precio: Double = 0.0,
    val stockActual: Int = 0,
    val stockMinimo: Int = 0,
    val tiendaId: Int = 1
) {
    fun toEntity(): ProductoEntity = ProductoEntity(
        id = id ?: 0,
        codigoBarras = codigoBarras,
        codigoInterno = codigoInterno,
        nombre = nombre,
        categoria = categoria,
        descripcion = descripcion,
        precio = precio,
        stockActual = stockActual,
        stockMinimo = stockMinimo,
        tiendaId = tiendaId
    )

    companion object {
        fun fromEntity(e: ProductoEntity): ProductoRemoteDto = ProductoRemoteDto(
            id = if (e.id > 0) e.id else null,
            codigoBarras = e.codigoBarras,
            codigoInterno = e.codigoInterno,
            nombre = e.nombre,
            categoria = e.categoria,
            descripcion = e.descripcion,
            precio = e.precio,
            stockActual = e.stockActual,
            stockMinimo = e.stockMinimo,
            tiendaId = e.tiendaId
        )
    }
}

data class StockPatchDto(
    val stockActual: Int
)

data class MovimientoRemoteDto(
    val id: Int? = null,
    val productoId: Int = 0,
    val tiendaId: Int = 1,
    val tipoMovimiento: String = "ENTRADA",
    val cantidad: Int = 0,
    val fechaHoraUtc: String = "",
    val operadorAnonimoId: String = "",
    val observaciones: String = ""
) {
    fun toEntity(): MovimientoEntity = MovimientoEntity(
        id = id ?: 0,
        productoId = productoId,
        tiendaId = tiendaId,
        tipoMovimiento = tipoMovimiento,
        cantidad = cantidad,
        fechaHoraUtc = fechaHoraUtc,
        operadorAnonimoId = operadorAnonimoId,
        observaciones = observaciones
    )

    companion object {
        fun fromEntity(e: MovimientoEntity): MovimientoRemoteDto = MovimientoRemoteDto(
            id = if (e.id > 0) e.id else null,
            productoId = e.productoId,
            tiendaId = e.tiendaId,
            tipoMovimiento = e.tipoMovimiento,
            cantidad = e.cantidad,
            fechaHoraUtc = e.fechaHoraUtc,
            operadorAnonimoId = e.operadorAnonimoId,
            observaciones = e.observaciones
        )
    }
}

data class ObservacionesPatchDto(
    val observaciones: String
)

data class AlertaRemoteDto(
    val id: Int? = null,
    val productoId: Int = 0,
    val nombreProducto: String = "",
    val tiendaId: Int = 1,
    val stockActual: Int = 0,
    val stockMinimo: Int = 0,
    val fechaAlerta: String = "",
    val resuelta: Boolean = false
) {
    fun toEntity(): AlertaEntity = AlertaEntity(
        id = id ?: 0,
        productoId = productoId,
        nombreProducto = nombreProducto,
        tiendaId = tiendaId,
        stockActual = stockActual,
        stockMinimo = stockMinimo,
        fechaAlerta = fechaAlerta,
        resuelta = resuelta
    )

    companion object {
        fun fromEntity(e: AlertaEntity): AlertaRemoteDto = AlertaRemoteDto(
            id = if (e.id > 0) e.id else null,
            productoId = e.productoId,
            nombreProducto = e.nombreProducto,
            tiendaId = e.tiendaId,
            stockActual = e.stockActual,
            stockMinimo = e.stockMinimo,
            fechaAlerta = e.fechaAlerta,
            resuelta = e.resuelta
        )
    }
}

data class AlertaResolverDto(
    val resuelta: Boolean
)

data class ServiceHealthDto(
    val service: String? = null,
    val status: String? = null,
    val tiendas: Int? = null,
    val productos: Int? = null,
    val movimientos: Int? = null,
    val alertasActivas: Int? = null,
    val error: String? = null
)

data class GatewayHealthDto(
    val service: String? = null,
    val status: String? = null,
    val timestamp: String? = null,
    val microservices: Map<String, ServiceHealthDto>? = null
)

data class ApiErrorDto(
    val status: Int? = null,
    val message: String? = null
)
