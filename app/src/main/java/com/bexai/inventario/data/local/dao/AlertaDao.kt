package com.bexai.inventario.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.bexai.inventario.data.local.entity.AlertaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AlertaDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarAlerta(alerta: AlertaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarAlertas(alertas: List<AlertaEntity>)

    @Update
    suspend fun actualizarAlerta(alerta: AlertaEntity)

    @Delete
    suspend fun eliminarAlerta(alerta: AlertaEntity)

    @Query("SELECT * FROM alertas ORDER BY id DESC")
    fun listarTodas(): Flow<List<AlertaEntity>>

    @Query("SELECT * FROM alertas WHERE resuelta = 0 ORDER BY id DESC")
    fun listarActivas(): Flow<List<AlertaEntity>>

    @Query("SELECT * FROM alertas WHERE productoId = :productoId AND resuelta = 0 LIMIT 1")
    suspend fun buscarActivaPorProducto(productoId: Int): AlertaEntity?

    @Query("SELECT * FROM alertas WHERE id = :id")
    suspend fun obtenerPorId(id: Int): AlertaEntity?
}
