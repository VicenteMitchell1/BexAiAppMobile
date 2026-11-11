package com.bexai.inventario.data.repository

import android.util.Log
import com.bexai.inventario.data.local.dao.ProductoDao
import com.bexai.inventario.data.local.dao.TiendaDao
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.local.entity.TiendaEntity
import com.bexai.inventario.data.remote.RetrofitClient
import kotlinx.coroutines.flow.Flow

class InventarioRepository(
    private val productoDao: ProductoDao,
    private val tiendaDao: TiendaDao
) {
    private val api = RetrofitClient.api

    // ---------- Tiendas ----------

    fun listarTiendasLocales(): Flow<List<TiendaEntity>> = tiendaDao.listarActivas()

    suspend fun sincronizarTiendas(): Boolean {
        return try {
            val response = api.listarTiendas()
            if (response.isSuccessful && response.body() != null) {
                tiendaDao.insertarTiendas(response.body()!!)
                true
            } else false
        } catch (e: Exception) {
            Log.e("InventarioRepo", "Error sincronizando tiendas: ${e.message}")
            false
        }
    }

    // ---------- Productos ----------

    fun listarProductosPorTienda(tiendaId: Int): Flow<List<ProductoEntity>> =
        productoDao.listarPorTienda(tiendaId)

    fun listarTodosLosProductos(): Flow<List<ProductoEntity>> =
        productoDao.listarTodos()

    fun buscarEnTienda(tiendaId: Int, query: String): Flow<List<ProductoEntity>> =
        productoDao.buscarEnTienda(tiendaId, query)

    fun productosConQuiebre(): Flow<List<ProductoEntity>> =
        productoDao.productosConQuiebre()

    suspend fun buscarPorCodigoYTienda(codigo: String, tiendaId: Int): ProductoEntity? =
        productoDao.buscarPorCodigoYTienda(codigo, tiendaId)

    suspend fun buscarPorCodigo(codigo: String): List<ProductoEntity> =
        productoDao.buscarPorCodigo(codigo)

    suspend fun obtenerProductoPorId(id: Int): ProductoEntity? =
        productoDao.obtenerPorId(id)

    suspend fun actualizarProducto(producto: ProductoEntity) =
        productoDao.actualizarProducto(producto)

    suspend fun insertarProducto(producto: ProductoEntity) =
        productoDao.insertarProducto(producto)

    suspend fun sincronizarProductos(tiendaId: Int): Boolean {
        return try {
            val response = api.listarProductosPorTienda(tiendaId)
            if (response.isSuccessful && response.body() != null) {
                productoDao.insertarProductos(response.body()!!)
                true
            } else false
        } catch (e: Exception) {
            Log.e("InventarioRepo", "Error sincronizando productos: ${e.message}")
            false
        }
    }
}
