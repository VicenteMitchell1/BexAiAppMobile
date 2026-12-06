package com.bexai.inventario.data.repository

import android.util.Log
import com.bexai.inventario.data.local.dao.AlertaDao
import com.bexai.inventario.data.local.dao.MovimientoDao
import com.bexai.inventario.data.local.dao.ProductoDao
import com.bexai.inventario.data.local.entity.AlertaEntity
import com.bexai.inventario.data.local.entity.MovimientoEntity
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.remote.BackendRealtimeHub
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.remote.RetrofitClient
import com.bexai.inventario.data.remote.ServerConfig
import com.bexai.inventario.data.remote.dto.MovimientoRemoteDto
import com.bexai.inventario.data.remote.dto.ObservacionesPatchDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.format.DateTimeFormatter

class MovimientosRepository(
    private val movimientoDao: MovimientoDao,
    private val productoDao: ProductoDao,
    private val alertaDao: AlertaDao? = null
) {
    private fun api() = RetrofitClient.api
    private fun usaRemoto(): Boolean = ServerConfig.state.value.usaBackendRemoto

    fun listarRecientes(): Flow<List<MovimientoEntity>> = combine(
        ServerConfig.state,
        BackendRealtimeHub.movimientosRemotos,
        movimientoDao.listarRecientes()
    ) { cfg, remotos, locales ->
        if (cfg.usaBackendRemoto) remotos else locales
    }

    fun listarPorTienda(tiendaId: Int): Flow<List<MovimientoEntity>> =
        listarRecientes().map { lista ->
            if (tiendaId > 0) lista.filter { it.tiendaId == tiendaId } else lista
        }

    fun listarTodos(): Flow<List<MovimientoEntity>> = listarRecientes()

    suspend fun registrarMovimiento(
        producto: ProductoEntity,
        tipoMovimiento: String,
        cantidad: Int,
        operadorId: String,
        observaciones: String = ""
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

        if (!usaRemoto()) {
            return try {
                movimientoDao.insertarMovimiento(movimiento)
                productoDao.actualizarProducto(producto.copy(stockActual = nuevoStock))
                actualizarAlertaLocal(producto, nuevoStock, ahora)
                OperacionResultado.Exito(movimiento, "Movimiento guardado localmente")
            } catch (e: Exception) {
                Log.e("MovimientosRepo", "Error local: ${e.message}")
                OperacionResultado.Error("Error al guardar localmente: ${e.message}")
            }
        }

        return try {
            val resp = api().registrarMovimiento(MovimientoRemoteDto.fromEntity(movimiento))
            if (resp.isSuccessful && resp.body() != null) {
                val guardado = resp.body()!!.toEntity()
                BackendRealtimeHub.sincronizarAhora()
                OperacionResultado.Exito(guardado, "Movimiento registrado y sincronizado")
            } else {
                OperacionResultado.Error(RetrofitClient.extraerMensajeError(resp))
            }
        } catch (e: Exception) {
            Log.e("MovimientosRepo", "Error remoto: ${e.message}")
            OperacionResultado.Error("Sin conexión con movimientos-service: ${e.message}")
        }
    }

    suspend fun actualizarObservaciones(
        movimientoId: Int,
        observaciones: String
    ): OperacionResultado<MovimientoEntity> {
        if (!usaRemoto()) {
            return try {
                val actual = movimientoDao.obtenerPorId(movimientoId)
                    ?: return OperacionResultado.Error("Movimiento no encontrado")
                val actualizado = actual.copy(observaciones = observaciones.trim())
                movimientoDao.actualizarMovimiento(actualizado)
                OperacionResultado.Exito(actualizado, "Observaciones actualizadas localmente")
            } catch (e: Exception) {
                OperacionResultado.Error("Error local: ${e.message}")
            }
        }

        return try {
            val resp = api().actualizarObservacionesMovimiento(
                movimientoId,
                ObservacionesPatchDto(observaciones.trim())
            )
            if (resp.isSuccessful && resp.body() != null) {
                val actualizado = resp.body()!!.toEntity()
                BackendRealtimeHub.sincronizarAhora()
                OperacionResultado.Exito(actualizado, "Observaciones actualizadas en el servidor")
            } else {
                OperacionResultado.Error(RetrofitClient.extraerMensajeError(resp))
            }
        } catch (e: Exception) {
            OperacionResultado.Error("Sin conexión con movimientos-service: ${e.message}")
        }
    }

    suspend fun eliminarMovimiento(movimiento: MovimientoEntity): OperacionResultado<Unit> {
        if (!usaRemoto()) {
            return try {
                movimientoDao.eliminarMovimiento(movimiento)
                OperacionResultado.Exito(Unit, "Movimiento eliminado localmente")
            } catch (e: Exception) {
                OperacionResultado.Error("Error local: ${e.message}")
            }
        }

        return try {
            val resp = api().eliminarMovimiento(movimiento.id)
            if (resp.isSuccessful) {
                BackendRealtimeHub.sincronizarAhora()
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
