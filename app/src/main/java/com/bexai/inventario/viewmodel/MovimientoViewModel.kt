package com.bexai.inventario.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.inventario.data.local.AppDatabase
import com.bexai.inventario.data.local.entity.MovimientoEntity
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.model.RolUsuario
import com.bexai.inventario.data.model.SesionUsuario
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.repository.IInventarioRepository
import com.bexai.inventario.data.repository.IMovimientosRepository
import com.bexai.inventario.data.repository.InventarioRepository
import com.bexai.inventario.data.repository.MovimientosRepository
import com.bexai.inventario.domain.validation.MovimientoValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MovimientoEditState(
    val visible: Boolean = false,
    val movimiento: MovimientoEntity? = null,
    val observaciones: String = "",
    val errorObservaciones: String? = null
)

data class MovimientoUiState(
    val tipoMovimiento: String = "ENTRADA",
    val cantidad: String = "",
    val observaciones: String = "",
    val errorCantidad: String? = null,
    val errorObservaciones: String? = null,
    val esCargando: Boolean = false,
    val mensajeExito: String? = null,
    val mensajeError: String? = null,
    val productoActual: ProductoEntity? = null,
    val mostrarAlertaSinPermisoAjuste: Boolean = false,
    val editState: MovimientoEditState = MovimientoEditState(),
    val movimientoPendienteEliminar: MovimientoEntity? = null
)

class MovimientoViewModel(
    application: Application,
    private val invRepo: IInventarioRepository,
    private val repository: IMovimientosRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        invRepo = AppDatabase.getDatabase(application).let {
            InventarioRepository(it.productoDao(), it.tiendaDao())
        },
        repository = AppDatabase.getDatabase(application).let {
            MovimientosRepository(it.movimientoDao(), it.productoDao(), it.alertaDao())
        }
    )

    private val _uiState = MutableStateFlow(MovimientoUiState())
    val uiState: StateFlow<MovimientoUiState> = _uiState.asStateFlow()

    val movimientosRecientes: StateFlow<List<MovimientoEntity>> = repository.listarRecientes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun listarPorTienda(tiendaId: Int): StateFlow<List<MovimientoEntity>> =
        repository.listarPorTienda(tiendaId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun cargarProducto(productoId: Int) {
        viewModelScope.launch {
            val producto = invRepo.obtenerProductoPorId(productoId)
            _uiState.update { it.copy(productoActual = producto) }
        }
    }

    fun onTipoMovimientoChange(tipo: String, rol: RolUsuario = SesionUsuario.rolActual) {
        _uiState.update {
            it.copy(
                tipoMovimiento = tipo,
                errorCantidad = null,
                errorObservaciones = null,
                mensajeError = null,
                mostrarAlertaSinPermisoAjuste = (tipo == "AJUSTE" && !rol.puedeRealizarAjustes)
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

    fun registrarMovimiento(
        operadorId: String = SesionUsuario.operadorId,
        rol: RolUsuario = SesionUsuario.rolActual
    ) {
        val estado = _uiState.value
        val validacion = MovimientoValidator.validarMovimiento(
            producto = estado.productoActual,
            tipoMovimiento = estado.tipoMovimiento,
            cantidadTexto = estado.cantidad,
            observaciones = estado.observaciones,
            rol = rol
        )

        if (!validacion.esValido) {
            _uiState.update {
                it.copy(
                    mensajeError = validacion.errorGeneral,
                    errorCantidad = validacion.errorCantidad,
                    errorObservaciones = validacion.errorObservaciones
                )
            }
            return
        }

        val producto = estado.productoActual!!
        val cantidadInt = validacion.cantidadNumerica!!

        viewModelScope.launch {
            _uiState.update { it.copy(esCargando = true) }

            when (val res = repository.registrarMovimiento(
                producto = producto,
                tipoMovimiento = estado.tipoMovimiento,
                cantidad = cantidadInt,
                operadorId = operadorId,
                observaciones = estado.observaciones
            )) {
                is OperacionResultado.Exito -> {
                    val productoActualizado = invRepo.obtenerProductoPorId(producto.id)
                    _uiState.update {
                        MovimientoUiState(
                            productoActual = productoActualizado,
                            mensajeExito = "${res.mensaje} ($operadorId • ${estado.tipoMovimiento})"
                        )
                    }
                }
                is OperacionResultado.Error -> {
                    _uiState.update {
                        it.copy(
                            esCargando = false,
                            mensajeError = res.mensaje
                        )
                    }
                }
            }
        }
    }

    // ---------- Edición y Eliminación de Movimientos en Historial ----------

    fun abrirEditarObservaciones(movimiento: MovimientoEntity) {
        _uiState.update {
            it.copy(
                editState = MovimientoEditState(
                    visible = true,
                    movimiento = movimiento,
                    observaciones = movimiento.observaciones
                )
            )
        }
    }

    fun cerrarEditarObservaciones() {
        _uiState.update { it.copy(editState = MovimientoEditState()) }
    }

    fun onEditObservacionesChange(texto: String) {
        _uiState.update {
            it.copy(
                editState = it.editState.copy(observaciones = texto, errorObservaciones = null)
            )
        }
    }

    fun guardarObservacionesEditadas() {
        val edit = _uiState.value.editState
        val mov = edit.movimiento ?: return
        val error = MovimientoValidator.validarObservacionesActualizacion(
            tipoMovimiento = mov.tipoMovimiento,
            observaciones = edit.observaciones
        )
        if (error != null) {
            _uiState.update {
                it.copy(editState = edit.copy(errorObservaciones = error))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(esCargando = true) }
            when (val res = repository.actualizarObservaciones(mov.id, edit.observaciones)) {
                is OperacionResultado.Exito -> {
                    _uiState.update {
                        it.copy(
                            esCargando = false,
                            editState = MovimientoEditState(),
                            mensajeExito = res.mensaje
                        )
                    }
                }
                is OperacionResultado.Error -> {
                    _uiState.update {
                        it.copy(
                            esCargando = false,
                            mensajeError = res.mensaje
                        )
                    }
                }
            }
        }
    }

    fun solicitarEliminarMovimiento(movimiento: MovimientoEntity) {
        _uiState.update { it.copy(movimientoPendienteEliminar = movimiento) }
    }

    fun cancelarEliminarMovimiento() {
        _uiState.update { it.copy(movimientoPendienteEliminar = null) }
    }

    fun confirmarEliminarMovimiento() {
        val mov = _uiState.value.movimientoPendienteEliminar ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(esCargando = true, movimientoPendienteEliminar = null) }
            when (val res = repository.eliminarMovimiento(mov)) {
                is OperacionResultado.Exito -> {
                    _uiState.update { it.copy(esCargando = false, mensajeExito = res.mensaje) }
                }
                is OperacionResultado.Error -> {
                    _uiState.update { it.copy(esCargando = false, mensajeError = res.mensaje) }
                }
            }
        }
    }
}
