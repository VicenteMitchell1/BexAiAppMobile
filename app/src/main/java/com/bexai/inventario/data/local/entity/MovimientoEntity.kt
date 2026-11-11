package com.bexai.inventario.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "movimientos")
data class MovimientoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productoId: Int,
    val tiendaId: Int,
    val tipoMovimiento: String, // "ENTRADA", "SALIDA", "AJUSTE", "CONTEO"
    val cantidad: Int,
    val fechaHoraUtc: String, // ISO-8601 UTC
    val operadorAnonimoId: String, // e.g. "USR-OP-01"
    val observaciones: String = ""
)
