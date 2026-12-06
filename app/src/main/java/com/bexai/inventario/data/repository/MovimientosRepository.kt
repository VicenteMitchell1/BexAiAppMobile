package com.bexai.inventario.data.repository

import com.bexai.inventario.data.local.dao.AlertaDao
import com.bexai.inventario.data.local.dao.MovimientoDao
import com.bexai.inventario.data.local.dao.ProductoDao
import com.bexai.inventario.data.local.entity.AlertaEntity
import com.bexai.inventario.data.local.entity.MovimientoEntity
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.remote.BackendRealtimeHub
import com.bexai.inventario.data.remote.BexAiApiService
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.remote.RetrofitClient
import com.bexai.inventario.data.remote.ServerConfig
import com.bexai.inventario.data.remote.ServerConfigState
import com.bexai.inventario.data.remote.dto.MovimientoRemoteDto
import com.bexai.inventario.data.remote.dto.ObservacionesPatchDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.format.DateTimeFormatter

class MovimientosRepository(
    private val movimientoDao: MovimientoDao,
    private val productoDao: ProductoDao,
    private val alertaDao: AlertaDao? = null,
    private val apiProvider: () -> BexAiApiService = { RetrofitClient.api },
    private val syncCoordinator: suspend () -> Boolean = { BackendRealtimeHub.sincronizarAhora() },
    private val serverStateFlow: StateFlow<ServerConfigState> = ServerConfig.state,
    private val movimientosRemotosFlow: StateFlow<List<MovimientoEntity>> = BackendRealtimeHub.movimientosRemotos
) : BaseRepository(
    nombreModulo = "Movimientos",
    usaRemotoProvider = { serverStateFlow.value.usaBackendRemoto }
), IMovimientosRepository {

    override fun listarRecientes(): Flow<List<MovimientoEntity>> = combine(
        serverStateFlow,
        movimientosRemotosFlow,
        movimientoDao.listarRecientes()
    ) { cfg, remotos, locales ->
        if (cfg.usaBackendRemoto) remotos else locales
    }

    override fun listarPorTienda(tiendaId: Int): Flow<List<MovimientoEntity>> =
        listarRecientes().map { lista ->
            if (tiendaId > 0) lista.filter { it.tiendaId == tiendaId } else lista
        }

    override fun listarTodos(): Flow<List<MovimientoEntity>> = listarRecientes()

    override suspend fun registrarMovimiento(
        producto: ProductoEntity,
        tipoMovimiento: String,
        cantidad: Int,
        operadorId: String,
        observaciones: String
    ): OperacionResultado<MovimientoEntity> {
        val nuevoStock = when (tipoMovimiento) {
            "ENTRADA" -> producto.stockActual + cantidad
            "SALIDA" -> producto.stockActual - cantidad
            "AJUSTE", "CONTEO" -> cantidad
            else -> return OperacionResultado.Error("Tipo de movimiento inválido")
        }

        if (nuevoStock < 0) {
            return OperacionResultado.Error("Stock insuficiente. Disponible: ${producto.stockActual}")
        }

        val ahora = DateTimeFormatter.ISO_INSTANT.format(Instant.now())
        val movimiento = MovimientoEntity(
            productoId = producto.id,
            tiendaId = producto.tiendaId,
            tipoMovimiento = tipoMovimiento,
            cantidad = cantidad,
            fechaHoraUtc = ahora,
            operadorAnonimoId = operadorId.trim().uppercase(),
            observaciones = observaciones.trim()
        )

        if (!estaModoRemoto()) {
            return ejecutarLlamadaLocal {
                movimientoDao.insertarMovimiento(movimiento)
                productoDao.actualizarProducto(producto.copy(stockActual = nuevoStock))
                actualizarAlertaLocal(producto, nuevoStock, ahora)
                movimiento to "Movimiento guardado localmente"
            }
        }

        return ejecutarLlamadaRemota(
            servicioNombre = "movimientos-service",
            llamada = { apiProvider().registrarMovimiento(MovimientoRemoteDto.fromEntity(movimiento)) },
            onExito = { dto ->
                syncCoordinator()
                dto.toEntity() to "Movimiento registrado y sincronizado"
            }
        )
    }

    override suspend fun actualizarObservaciones(
        movimientoId: Int,
        observaciones: String
    ): OperacionResultado<MovimientoEntity> {
        if (!estaModoRemoto()) {
            return ejecutarLlamadaLocal {
                val actual = movimientoDao.obtenerPorId(movimientoId)
                    ?: throw IllegalStateException("Movimiento no encontrado")
                val actualizado = actual.copy(observaciones = observaciones.trim())
                movimientoDao.actualizarMovimiento(actualizado)
                actualizado to "Observaciones actualizadas localmente"
            }
        }

        return ejecutarLlamadaRemota(
            servicioNombre = "movimientos-service",
            llamada = {
                apiProvider().actualizarObservacionesMovimiento(
                    movimientoId,
                    ObservacionesPatchDto(observaciones.trim())
                )
            },
            onExito = { dto ->
                syncCoordinator()
                dto.toEntity() to "Observaciones actualizadas en el servidor"
            }
        )
    }

    override suspend fun eliminarMovimiento(movimiento: MovimientoEntity): OperacionResultado<Unit> {
        if (!estaModoRemoto()) {
            return ejecutarLlamadaLocal {
                movimientoDao.eliminarMovimiento(movimiento)
                Unit to "Movimiento eliminado localmente"
            }
        }

        return try {
            val resp = apiProvider().eliminarMovimiento(movimiento.id)
            if (resp.isSuccessful) {
                syncCoordinator()
                OperacionResultado.Exito(Unit, "Movimiento eliminado del servidor")
            } else {
                OperacionResultado.Error(RetrofitClient.extraerMensajeError(resp))
            }
        } catch (e: Exception) {
            OperacionResultado.Error("Sin conexión con movimientos-service: ${e.message}")
        }
    }

    private suspend fun actualizarAlertaLocal(producto: ProductoEntity, nuevoStock: Int, fecha: String) {
        val dao = alertaDao ?: return
        val existente = dao.buscarActivaPorProducto(producto.id)
        if (nuevoStock <= producto.stockMinimo) {
            if (existente != null) {
                dao.actualizarAlerta(existente.copy(stockActual = nuevoStock, fechaAlerta = fecha))
            } else {
                dao.insertarAlerta(
                    AlertaEntity(
                        productoId = producto.id,
                        nombreProducto = producto.nombre,
                        tiendaId = producto.tiendaId,
                        stockActual = nuevoStock,
                        stockMinimo = producto.stockMinimo,
                        fechaAlerta = fecha,
                        resuelta = false
                    )
                )
            }
        } else if (existente != null) {
            dao.actualizarAlerta(existente.copy(resuelta = true))
        }
    }
}
