package com.bexai.inventario.data.repository

import android.util.Log
import com.bexai.inventario.data.local.dao.MovimientoDao
import com.bexai.inventario.data.local.dao.ProductoDao
import com.bexai.inventario.data.local.entity.MovimientoEntity
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.remote.RetrofitClient
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

class MovimientosRepository(
    private val movimientoDao: MovimientoDao,
    private val productoDao: ProductoDao
) {
    private val api = RetrofitClient.api

    fun listarPorTienda(tiendaId: Int): Flow<List<MovimientoEntity>> =
        movimientoDao.listarPorTienda(tiendaId)

    fun listarTodos(): Flow<List<MovimientoEntity>> =
        movimientoDao.listarTodos()

    fun listarRecientes(): Flow<List<MovimientoEntity>> =
        movimientoDao.listarRecientes()

    /**
     * Registra un movimiento de inventario y actualiza el stock del producto.
     * Retorna true si el movimiento fue exitoso, false si hubo un error.
     */
    suspend fun registrarMovimiento(
        producto: ProductoEntity,
        tipoMovimiento: String,
        cantidad: Int,
        operadorId: String,
        observaciones: String = ""
    ): Boolean {
        val nuevoStock = when (tipoMovimiento) {
            "ENTRADA" -> producto.stockActual + cantidad
            "SALIDA" -> producto.stockActual - cantidad
            "AJUSTE" -> cantidad // El ajuste establece directamente la cantidad
            "CONTEO" -> cantidad // El conteo también establece la cantidad real
            else -> return false
        }

        if (nuevoStock < 0) return false

        val ahora = DateTimeFormatter.ISO_INSTANT.format(Instant.now())

        val movimiento = MovimientoEntity(
            productoId = producto.id,
            tiendaId = producto.tiendaId,
            tipoMovimiento = tipoMovimiento,
            cantidad = cantidad,
            fechaHoraUtc = ahora,
            operadorAnonimoId = operadorId,
            observaciones = observaciones
        )

        return try {
            // Guardar localmente
            movimientoDao.insertarMovimiento(movimiento)
            productoDao.actualizarProducto(producto.copy(stockActual = nuevoStock))

            // Intentar sincronizar con el backend (no bloquea si falla)
            try {
                api.registrarMovimiento(movimiento)
            } catch (e: Exception) {
                Log.e("MovimientosRepo", "Sin conexión al backend: ${e.message}")
            }
            true
        } catch (e: Exception) {
            Log.e("MovimientosRepo", "Error registrando movimiento: ${e.message}")
            false
        }
    }
}
