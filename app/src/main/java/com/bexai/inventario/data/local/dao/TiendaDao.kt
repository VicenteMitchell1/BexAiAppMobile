package com.bexai.inventario.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bexai.inventario.data.local.entity.TiendaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TiendaDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTiendas(tiendas: List<TiendaEntity>)

    @Query("SELECT * FROM tiendas WHERE activa = 1 ORDER BY nombre ASC")
    fun listarActivas(): Flow<List<TiendaEntity>>

    @Query("SELECT * FROM tiendas WHERE id = :id")
    suspend fun obtenerPorId(id: Int): TiendaEntity?
}
