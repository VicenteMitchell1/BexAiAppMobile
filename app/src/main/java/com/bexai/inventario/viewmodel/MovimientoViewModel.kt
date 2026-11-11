package com.bexai.inventario.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.inventario.data.local.AppDatabase
import com.bexai.inventario.data.local.entity.MovimientoEntity
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.model.RolUsuario
import com.bexai.inventario.data.model.SesionUsuario
import com.bexai.inventario.data.repository.MovimientosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MovimientoUiState(
    val tipoMovimiento: String = "ENTRADA",
    val cantidad: String = "",
    val observaciones: String = "",
    val errorCantidad: String? = null,
    val errorObservaciones: String? = null,
    val esCargando: Boolean = false,
    val mensajeExito: String? = null,
    val mensajeError: String? = null,
    val productoActual: ProductoEntity? = null
)

class MovimientoViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = MovimientosRepository(db.movimientoDao(), db.productoDao())

    private val _uiState = MutableStateFlow(MovimientoUiState())
    val uiState: StateFlow<MovimientoUiState> = _uiState.asStateFlow()

    val movimientosRecientes: StateFlow<List<MovimientoEntity>> = repository.listarRecientes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun listarPorTienda(tiendaId: Int): StateFlow<List<MovimientoEntity>> =
        repository.listarPorTienda(tiendaId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun cargarProducto(productoId: Int) {
        viewModelScope.launch {
            val producto = db.productoDao().obtenerPorId(productoId)
            _uiState.update { it.copy(productoActual = producto) }
        }
    }

    fun onTipoMovimientoChange(tipo: String) {
        _uiState.update {
            it.copy(
                tipoMovimiento = tipo,
                errorCantidad = null,
                errorObservaciones = null,
                mensajeError = null
            )
        }
    }

    fun onCantidadChange(nuevaCantidad: String) {
        _uiState.update { it.copy(cantidad = nuevaCantidad, errorCantidad = null) }
    }

    fun onObservacionesChange(nuevasObs: String) {
        _uiState.update { it.copy(observaciones = nuevasObs, errorObservaciones = null) }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeExito = null, mensajeError = null) }
    }

    /**
     * Registra un movimiento aplicando:
     * 1. Validación de perfil/rol (RBAC): Sólo Bodega o Gerencia pueden realizar AJUSTE de stock.
     * 2. Reglas de Negocio en Inventario:
     *    - Cantidad válida (> 0) y límite de seguridad operacional (máx. 5.000 un.).
     *    - Control de stock insuficiente en salidas.
     *    - Justificación obligatoria (mín. 10 caracteres) en ajustes directos para auditoría.
     */
    fun registrarMovimiento(
        operadorId: String = SesionUsuario.operadorId,
        rol: RolUsuario = SesionUsuario.rolActual
    ) {
        val estado = _uiState.value
        val producto = estado.productoActual ?: run {
            _uiState.update { it.copy(mensajeError = "No se ha cargado un producto") }
            return
        }

        // VALIDACIÓN 1: Permisos según Perfil de Usuario (RBAC)
        if (estado.tipoMovimiento == "AJUSTE" && !rol.puedeRealizarAjustes) {
            _uiState.update {
                it.copy(
                    mensajeError = "Acceso denegado: El perfil '${rol.titulo}' no tiene privilegios para realizar Ajuste Directo de stock. Operación reservada para Jefe de Bodega o Gerencia."
                )
            }
            return
        }

        // VALIDACIÓN 2: Reglas de Negocio en Movimientos de Stock
        val cantidadInt = estado.cantidad.toIntOrNull()
        if (cantidadInt == null || cantidadInt <= 0) {
            _uiState.update { it.copy(errorCantidad = "Ingrese una cantidad numérica mayor a 0") }
            return
        }

        // 2.1 Límite superior operacional para evitar errores de digitación
        if (cantidadInt > 5000) {
            _uiState.update {
                it.copy(errorCantidad = "La cantidad excede el límite permitido por operación (máx. 5.000 unidades)")
            }
            return
        }

        // 2.2 Validación de stock disponible en salidas
        if (estado.tipoMovimiento == "SALIDA" && cantidadInt > producto.stockActual) {
            _uiState.update {
                it.copy(errorCantidad = "Stock insuficiente en tienda. Disponible: ${producto.stockActual} unidades")
            }
            return
        }

        // 2.3 Justificación obligatoria para ajustes directos (auditoría trazable)
        if (estado.tipoMovimiento == "AJUSTE" && estado.observaciones.trim().length < 10) {
            _uiState.update {
                it.copy(
                    errorObservaciones = "Los ajustes directos exigen justificar el motivo (mínimo 10 caracteres)"
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(esCargando = true) }

            val exito = repository.registrarMovimiento(
                producto = producto,
                tipoMovimiento = estado.tipoMovimiento,
                cantidad = cantidadInt,
                operadorId = operadorId,
                observaciones = estado.observaciones
            )

            if (exito) {
                // Recargar el producto actualizado
                val productoActualizado = db.productoDao().obtenerPorId(producto.id)
                _uiState.update {
                    MovimientoUiState(
                        productoActual = productoActualizado,
                        mensajeExito = "Movimiento registrado exitosamente por $operadorId (${estado.tipoMovimiento})"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        esCargando = false,
                        mensajeError = "Error al registrar el movimiento en base de datos"
                    )
                }
            }
        }
    }
}
