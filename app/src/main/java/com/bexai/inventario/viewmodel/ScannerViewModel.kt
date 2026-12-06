package com.bexai.inventario.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.inventario.data.local.AppDatabase
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.repository.IInventarioRepository
import com.bexai.inventario.data.repository.InventarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScannerUiState(
    val codigoIngresado: String = "",
    val productoEncontrado: ProductoEntity? = null,
    val todosLosResultados: List<ProductoEntity> = emptyList(),
    val esBuscando: Boolean = false,
    val mensajeError: String? = null,
    val tiendaActivaId: Int = 0
)

class ScannerViewModel(
    application: Application,
    private val repository: IInventarioRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        AppDatabase.getDatabase(application).let { InventarioRepository(it.productoDao(), it.tiendaDao()) }
    )

    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    val codigosDePrueba = listOf(
        "7801234567890" to "Parlante Bluetooth Pro",
        "7801234567891" to "Cargador USB-C Rápido",
        "7809876543210" to "Set Sartenes Antiadherentes",
        "7809876543211" to "Aspiradora Compacta 1200W",
        "7802222333444" to "Café Premium 1kg",
        "7802222333445" to "Aceite de Oliva Extra Virgen",
        "7803333444555" to "Polera Algodón Orgánico",
        "7803333444556" to "Taladro Percutor 750W",
        "7804444555666" to "Llave Francesa Ajustable",
        "7805555666777" to "Audífonos Inalámbricos ANC"
    )

    fun setTiendaActiva(tiendaId: Int) {
        _uiState.update { it.copy(tiendaActivaId = tiendaId) }
    }

    fun onCodigoChange(nuevoCodigo: String) {
        _uiState.update { it.copy(codigoIngresado = nuevoCodigo, mensajeError = null) }
    }

    fun buscarProducto() {
        val codigo = _uiState.value.codigoIngresado.trim()
        if (codigo.isBlank()) {
            _uiState.update { it.copy(mensajeError = "Ingrese o escanee un código de barras") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(esBuscando = true, mensajeError = null) }

            val tiendaId = _uiState.value.tiendaActivaId
            val productoLocal = if (tiendaId > 0) {
                repository.buscarPorCodigoYTienda(codigo, tiendaId)
            } else null

            val todosResultados = repository.buscarPorCodigo(codigo)

            _uiState.update {
                it.copy(
                    esBuscando = false,
                    productoEncontrado = productoLocal ?: todosResultados.firstOrNull(),
                    todosLosResultados = todosResultados,
                    mensajeError = if (todosResultados.isEmpty()) "Producto no encontrado con código: $codigo" else null
                )
            }
        }
    }

    fun seleccionarCodigoPrueba(codigo: String) {
        _uiState.update { it.copy(codigoIngresado = codigo, mensajeError = null) }
        buscarProducto()
    }

    fun limpiarResultados() {
        _uiState.update {
            ScannerUiState(tiendaActivaId = it.tiendaActivaId)
        }
    }
}
