package com.bexai.inventario.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.bexai.inventario.data.local.entity.MovimientoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MovimientoDao {

    @Insert
    suspend fun insertarMovimiento(movimiento: MovimientoEntity)

    @Update
    suspend fun actualizarMovimiento(movimiento: MovimientoEntity)

    @Delete
    suspend fun eliminarMovimiento(movimiento: MovimientoEntity)

    @Query("SELECT * FROM movimientos WHERE id = :id")
    suspend fun obtenerPorId(id: Int): MovimientoEntity?

    @Query("SELECT * FROM movimientos WHERE tiendaId = :tiendaId ORDER BY fechaHoraUtc DESC")
    fun listarPorTienda(tiendaId: Int): Flow<List<MovimientoEntity>>

    @Query("SELECT * FROM movimientos ORDER BY fechaHoraUtc DESC")
    fun listarTodos(): Flow<List<MovimientoEntity>>

    @Query("SELECT * FROM movimientos ORDER BY fechaHoraUtc DESC LIMIT 100")
    fun listarRecientes(): Flow<List<MovimientoEntity>>
}
