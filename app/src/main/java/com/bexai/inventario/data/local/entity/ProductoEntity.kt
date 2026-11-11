package com.bexai.inventario.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "productos")
data class ProductoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val codigoBarras: String,
    val codigoInterno: String,
    val nombre: String,
    val categoria: String,
    val descripcion: String,
    val precio: Double,
    val stockActual: Int,
    val stockMinimo: Int,
    val tiendaId: Int
)
