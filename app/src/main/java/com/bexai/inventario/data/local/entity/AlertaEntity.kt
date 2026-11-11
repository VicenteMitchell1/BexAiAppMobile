package com.bexai.inventario.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alertas")
data class AlertaEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productoId: Int,
    val nombreProducto: String,
    val tiendaId: Int,
    val stockActual: Int,
    val stockMinimo: Int,
    val fechaAlerta: String,
    val resuelta: Boolean = false
)
