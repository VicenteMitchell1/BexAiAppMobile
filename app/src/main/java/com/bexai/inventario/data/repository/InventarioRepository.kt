package com.bexai.inventario.data.repository

import com.bexai.inventario.data.local.dao.ProductoDao
import com.bexai.inventario.data.local.dao.TiendaDao
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.local.entity.TiendaEntity
import com.bexai.inventario.data.remote.BackendRealtimeHub
import com.bexai.inventario.data.remote.BexAiApiService
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.remote.RetrofitClient
import com.bexai.inventario.data.remote.ServerConfig
import com.bexai.inventario.data.remote.ServerConfigState
import com.bexai.inventario.data.remote.dto.ProductoRemoteDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class InventarioRepository(
    private val productoDao: ProductoDao,
    private val tiendaDao: TiendaDao,
    private val apiProvider: () -> BexAiApiService = { RetrofitClient.api },
    private val syncCoordinator: suspend () -> Boolean = { BackendRealtimeHub.sincronizarAhora() },
    private val serverStateFlow: StateFlow<ServerConfigState> = ServerConfig.state,
    private val tiendasRemotasFlow: StateFlow<List<TiendaEntity>> = BackendRealtimeHub.tiendasRemotas,
    private val productosRemotosFlow: StateFlow<List<ProductoEntity>> = BackendRealtimeHub.productosRemotos
) : BaseRepository(
    nombreModulo = "Inventario",
    usaRemotoProvider = { serverStateFlow.value.usaBackendRemoto }
), IInventarioRepository {

    // ---------- Tiendas ----------

    override fun listarTiendas(): Flow<List<TiendaEntity>> = combine(
        serverStateFlow,
        tiendasRemotasFlow,
        tiendaDao.listarActivas()
    ) { cfg, remotas, locales ->
        if (cfg.usaBackendRemoto) remotas else locales
    }

    override fun listarTiendasLocales(): Flow<List<TiendaEntity>> = listarTiendas()

    override suspend fun sincronizarTiendas(): Boolean = syncCoordinator()

    // ---------- Productos ----------

    override fun listarTodosLosProductos(): Flow<List<ProductoEntity>> = combine(
        serverStateFlow,
        productosRemotosFlow,
        productoDao.listarTodos()
    ) { cfg, remotos, locales ->
        if (cfg.usaBackendRemoto) remotos else locales
    }

    override fun listarProductosPorTienda(tiendaId: Int): Flow<List<ProductoEntity>> =
        listarTodosLosProductos().map { lista ->
            if (tiendaId > 0) lista.filter { it.tiendaId == tiendaId } else lista
        }

    override fun productosConQuiebre(): Flow<List<ProductoEntity>> =
        listarTodosLosProductos().map { lista ->
            lista.filter { it.stockActual <= it.stockMinimo }
        }

    override suspend fun buscarPorCodigoYTienda(codigo: String, tiendaId: Int): ProductoEntity? {
        val codigoLimpio = codigo.trim()
        if (estaModoRemoto()) {
            return try {
                val resp = apiProvider().buscarProductoPorCodigo(codigoLimpio, tiendaId)
                if (resp.isSuccessful && resp.body() != null) {
                    resp.body()!!.toEntity()
                } else {
                    productosRemotosFlow.value.firstOrNull {
                        it.codigoBarras == codigoLimpio && (tiendaId <= 0 || it.tiendaId == tiendaId)
                    }
                }
            } catch (e: Exception) {
                registrarError("Error buscando producto remoto: ${e.message}")
                productosRemotosFlow.value.firstOrNull {
                    it.codigoBarras == codigoLimpio && (tiendaId <= 0 || it.tiendaId == tiendaId)
                }
            }
        }
        return productoDao.buscarPorCodigoYTienda(codigoLimpio, tiendaId)
    }

    override suspend fun buscarPorCodigo(codigo: String): List<ProductoEntity> {
        val codigoLimpio = codigo.trim()
        if (estaModoRemoto()) {
            val enCache = productosRemotosFlow.value.filter { it.codigoBarras == codigoLimpio }
            if (enCache.isNotEmpty()) return enCache
            return try {
                val resp = apiProvider().buscarProductoPorCodigo(codigoLimpio, 0)
                if (resp.isSuccessful && resp.body() != null) listOf(resp.body()!!.toEntity()) else emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        }
        return productoDao.buscarPorCodigo(codigoLimpio)
    }

    override suspend fun obtenerProductoPorId(id: Int): ProductoEntity? {
        if (estaModoRemoto()) {
            val enMemoria = productosRemotosFlow.value.firstOrNull { it.id == id }
            if (enMemoria != null) return enMemoria
            return try {
                val resp = apiProvider().listarTodosProductos()
                if (resp.isSuccessful && resp.body() != null) {
                    resp.body()!!.map { it.toEntity() }.firstOrNull { it.id == id }
                } else null
            } catch (_: Exception) {
                null
            }
        }
        return productoDao.obtenerPorId(id)
    }

    override suspend fun crearProducto(producto: ProductoEntity): OperacionResultado<ProductoEntity> {
        if (!estaModoRemoto()) {
            return ejecutarLlamadaLocal {
                productoDao.insertarProducto(producto.copy(id = 0))
                producto to "Producto guardado localmente"
            }
        }

        return ejecutarLlamadaRemota(
            servicioNombre = "catalogo-service",
            llamada = { apiProvider().crearProducto(ProductoRemoteDto.fromEntity(producto.copy(id = 0))) },
            onExito = { dto ->
                syncCoordinator()
                dto.toEntity() to "Producto creado en catálogo"
            }
        )
    }

    override suspend fun actualizarProducto(producto: ProductoEntity): OperacionResultado<ProductoEntity> {
        if (!estaModoRemoto()) {
            return ejecutarLlamadaLocal {
                productoDao.actualizarProducto(producto)
                producto to "Producto actualizado localmente"
            }
        }

        return ejecutarLlamadaRemota(
            servicioNombre = "catalogo-service",
            llamada = { apiProvider().actualizarProducto(producto.id, ProductoRemoteDto.fromEntity(producto)) },
            onExito = { dto ->
                syncCoordinator()
                dto.toEntity() to "Producto actualizado en tiempo real"
            }
        )
    }

    override suspend fun eliminarProducto(producto: ProductoEntity): OperacionResultado<Unit> {
        if (!estaModoRemoto()) {
            return ejecutarLlamadaLocal {
                productoDao.eliminarProducto(producto)
                Unit to "Producto eliminado localmente"
            }
        }

        return try {
            val resp = apiProvider().eliminarProducto(producto.id)
            if (resp.isSuccessful) {
                syncCoordinator()
                OperacionResultado.Exito(Unit, "Producto eliminado del servidor")
            } else {
                OperacionResultado.Error(RetrofitClient.extraerMensajeError(resp))
            }
        } catch (e: Exception) {
            OperacionResultado.Error("Sin conexión con catalogo-service: ${e.message}")
        }
    }

    override suspend fun sincronizarProductos(tiendaId: Int): Boolean = syncCoordinator()

    override suspend fun cargarDatosDePrueba(
        tiendas: List<TiendaEntity>,
        productos: List<ProductoEntity>
    ) {
        tiendaDao.insertarTiendas(tiendas)
        productoDao.insertarProductos(productos)
    }
}
