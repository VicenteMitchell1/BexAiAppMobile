package com.bexai.inventario.data.repository

import android.util.Log
import com.bexai.inventario.data.local.dao.ProductoDao
import com.bexai.inventario.data.local.dao.TiendaDao
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.local.entity.TiendaEntity
import com.bexai.inventario.data.remote.BackendRealtimeHub
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.remote.RetrofitClient
import com.bexai.inventario.data.remote.ServerConfig
import com.bexai.inventario.data.remote.dto.ProductoRemoteDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class InventarioRepository(
    private val productoDao: ProductoDao,
    private val tiendaDao: TiendaDao
) {
    private fun api() = RetrofitClient.api
    private fun usaRemoto(): Boolean = ServerConfig.state.value.usaBackendRemoto

    // ---------- Tiendas ----------

    fun listarTiendas(): Flow<List<TiendaEntity>> = combine(
        ServerConfig.state,
        BackendRealtimeHub.tiendasRemotas,
        tiendaDao.listarActivas()
    ) { cfg, remotas, locales ->
        if (cfg.usaBackendRemoto) remotas else locales
    }

    fun listarTiendasLocales(): Flow<List<TiendaEntity>> = listarTiendas()

    suspend fun sincronizarTiendas(): Boolean {
        return BackendRealtimeHub.sincronizarAhora()
    }

    // ---------- Productos ----------

    fun listarTodosLosProductos(): Flow<List<ProductoEntity>> = combine(
        ServerConfig.state,
        BackendRealtimeHub.productosRemotos,
        productoDao.listarTodos()
    ) { cfg, remotos, locales ->
        if (cfg.usaBackendRemoto) remotos else locales
    }

    fun listarProductosPorTienda(tiendaId: Int): Flow<List<ProductoEntity>> =
        listarTodosLosProductos().map { lista ->
            if (tiendaId > 0) lista.filter { it.tiendaId == tiendaId } else lista
        }

    fun productosConQuiebre(): Flow<List<ProductoEntity>> =
        listarTodosLosProductos().map { lista ->
            lista.filter { it.stockActual <= it.stockMinimo }
        }

    suspend fun buscarPorCodigoYTienda(codigo: String, tiendaId: Int): ProductoEntity? {
        val codigoLimpio = codigo.trim()
        if (usaRemoto()) {
            return try {
                val resp = api().buscarProductoPorCodigo(codigoLimpio, tiendaId)
                if (resp.isSuccessful && resp.body() != null) {
                    resp.body()!!.toEntity()
                } else {
                    BackendRealtimeHub.productosRemotos.value.firstOrNull {
                        it.codigoBarras == codigoLimpio && (tiendaId <= 0 || it.tiendaId == tiendaId)
                    }
                }
            } catch (e: Exception) {
                Log.e("InventarioRepo", "Error buscando producto remoto: ${e.message}")
                BackendRealtimeHub.productosRemotos.value.firstOrNull {
                    it.codigoBarras == codigoLimpio && (tiendaId <= 0 || it.tiendaId == tiendaId)
                }
            }
        }
        return productoDao.buscarPorCodigoYTienda(codigoLimpio, tiendaId)
    }

    suspend fun buscarPorCodigo(codigo: String): List<ProductoEntity> {
        val codigoLimpio = codigo.trim()
        if (usaRemoto()) {
            val enCache = BackendRealtimeHub.productosRemotos.value.filter { it.codigoBarras == codigoLimpio }
            if (enCache.isNotEmpty()) return enCache
            return try {
                val resp = api().buscarProductoPorCodigo(codigoLimpio, 0)
                if (resp.isSuccessful && resp.body() != null) listOf(resp.body()!!.toEntity()) else emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        }
        return productoDao.buscarPorCodigo(codigoLimpio)
    }

    suspend fun obtenerProductoPorId(id: Int): ProductoEntity? {
        if (usaRemoto()) {
            val enMemoria = BackendRealtimeHub.productosRemotos.value.firstOrNull { it.id == id }
            if (enMemoria != null) return enMemoria
            return try {
                val resp = api().listarTodosProductos()
                if (resp.isSuccessful && resp.body() != null) {
                    resp.body()!!.map { it.toEntity() }.firstOrNull { it.id == id }
                } else null
            } catch (_: Exception) {
                null
            }
        }
        return productoDao.obtenerPorId(id)
    }

    suspend fun crearProducto(producto: ProductoEntity): OperacionResultado<ProductoEntity> {
        if (!usaRemoto()) {
            return try {
                productoDao.insertarProducto(producto.copy(id = 0))
                OperacionResultado.Exito(producto, "Producto guardado localmente")
            } catch (e: Exception) {
                OperacionResultado.Error("Error local: ${e.message}")
            }
        }

        return try {
            val resp = api().crearProducto(ProductoRemoteDto.fromEntity(producto.copy(id = 0)))
            if (resp.isSuccessful && resp.body() != null) {
                val creado = resp.body()!!.toEntity()
                BackendRealtimeHub.sincronizarAhora()
                OperacionResultado.Exito(creado, "Producto creado en catálogo")
            } else {
                OperacionResultado.Error(RetrofitClient.extraerMensajeError(resp))
            }
        } catch (e: Exception) {
            OperacionResultado.Error("Sin conexión con catalogo-service: ${e.message}")
        }
    }

    suspend fun actualizarProducto(producto: ProductoEntity): OperacionResultado<ProductoEntity> {
        if (!usaRemoto()) {
            return try {
                productoDao.actualizarProducto(producto)
                OperacionResultado.Exito(producto, "Producto actualizado localmente")
            } catch (e: Exception) {
                OperacionResultado.Error("Error local: ${e.message}")
            }
        }

        return try {
            val resp = api().actualizarProducto(producto.id, ProductoRemoteDto.fromEntity(producto))
            if (resp.isSuccessful && resp.body() != null) {
                val actualizado = resp.body()!!.toEntity()
                BackendRealtimeHub.sincronizarAhora()
                OperacionResultado.Exito(actualizado, "Producto actualizado en tiempo real")
            } else {
                OperacionResultado.Error(RetrofitClient.extraerMensajeError(resp))
            }
        } catch (e: Exception) {
            OperacionResultado.Error("Sin conexión con catalogo-service: ${e.message}")
        }
    }

    suspend fun eliminarProducto(producto: ProductoEntity): OperacionResultado<Unit> {
        if (!usaRemoto()) {
            return try {
                productoDao.eliminarProducto(producto)
                OperacionResultado.Exito(Unit, "Producto eliminado localmente")
            } catch (e: Exception) {
                OperacionResultado.Error("Error local: ${e.message}")
            }
        }

        return try {
            val resp = api().eliminarProducto(producto.id)
            if (resp.isSuccessful) {
                BackendRealtimeHub.sincronizarAhora()
                OperacionResultado.Exito(Unit, "Producto eliminado del servidor")
            } else {
                OperacionResultado.Error(RetrofitClient.extraerMensajeError(resp))
            }
        } catch (e: Exception) {
            OperacionResultado.Error("Sin conexión con catalogo-service: ${e.message}")
        }
    }

    suspend fun sincronizarProductos(tiendaId: Int): Boolean {
        return BackendRealtimeHub.sincronizarAhora()
    }
}
