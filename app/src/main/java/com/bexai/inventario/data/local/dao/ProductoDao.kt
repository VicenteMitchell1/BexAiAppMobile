package com.bexai.inventario.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.bexai.inventario.data.local.entity.ProductoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarProducto(producto: ProductoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarProductos(productos: List<ProductoEntity>)

    @Update
    suspend fun actualizarProducto(producto: ProductoEntity)

    @Delete
    suspend fun eliminarProducto(producto: ProductoEntity)

    @Query("SELECT * FROM productos WHERE tiendaId = :tiendaId ORDER BY nombre ASC")
    fun listarPorTienda(tiendaId: Int): Flow<List<ProductoEntity>>

    @Query("SELECT * FROM productos ORDER BY nombre ASC")
    fun listarTodos(): Flow<List<ProductoEntity>>

    @Query("SELECT * FROM productos WHERE codigoBarras = :codigo AND tiendaId = :tiendaId LIMIT 1")
    suspend fun buscarPorCodigoYTienda(codigo: String, tiendaId: Int): ProductoEntity?

    @Query("SELECT * FROM productos WHERE codigoBarras = :codigo")
    suspend fun buscarPorCodigo(codigo: String): List<ProductoEntity>

    @Query("""
        SELECT * FROM productos
        WHERE tiendaId = :tiendaId
        AND (nombre LIKE '%' || :query || '%' OR codigoBarras LIKE '%' || :query || '%' OR codigoInterno LIKE '%' || :query || '%')
        ORDER BY nombre ASC
    """)
    fun buscarEnTienda(tiendaId: Int, query: String): Flow<List<ProductoEntity>>

    @Query("SELECT * FROM productos WHERE stockActual <= stockMinimo")
    fun productosConQuiebre(): Flow<List<ProductoEntity>>

    @Query("SELECT * FROM productos WHERE id = :id")
    suspend fun obtenerPorId(id: Int): ProductoEntity?
}
