package com.bexai.inventario.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.bexai.inventario.data.model.Identificable

@Entity(
    tableName = "usuarios",
    indices = [Index(value = ["operadorId"], unique = true)]
)
data class UsuarioEntity(
    @PrimaryKey(autoGenerate = true) override val id: Int = 0,
    val operadorId: String,
    val nombreCompleto: String,
    val correo: String,
    val rolClave: String,
    val pin: String,
    val tiendaAsignadaId: Int = 1,
    val activo: Boolean = true
) : Identificable
