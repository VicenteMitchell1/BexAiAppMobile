package com.bexai.inventario.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tiendas")
data class TiendaEntity(
    @PrimaryKey val id: Int,
    val nombre: String,
    val tipo: String, // "TIENDA", "SUCURSAL", "BODEGA"
    val direccion: String,
    val latitud: Double,
    val longitud: Double,
    val activa: Boolean = true
)
