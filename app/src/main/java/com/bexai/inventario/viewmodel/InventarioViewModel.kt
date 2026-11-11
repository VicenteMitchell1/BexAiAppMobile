package com.bexai.inventario.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.inventario.data.local.AppDatabase
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.local.entity.TiendaEntity
import com.bexai.inventario.data.repository.InventarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InventarioUiState(
    val busqueda: String = "",
    val esCargando: Boolean = false,
    val mensajeError: String? = null,
    val mensajeExito: String? = null,
    val tiendaActivaId: Int = 0,
    val tiendaActivaNombre: String = ""
)

class InventarioViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = InventarioRepository(db.productoDao(), db.tiendaDao())

    private val _uiState = MutableStateFlow(InventarioUiState())
    val uiState: StateFlow<InventarioUiState> = _uiState.asStateFlow()

    val tiendas: StateFlow<List<TiendaEntity>> = repository.listarTiendasLocales()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todosLosProductos: StateFlow<List<ProductoEntity>> = repository.listarTodosLosProductos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val productosConQuiebre: StateFlow<List<ProductoEntity>> = repository.productosConQuiebre()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setTiendaActiva(id: Int, nombre: String) {
        _uiState.update { it.copy(tiendaActivaId = id, tiendaActivaNombre = nombre) }
    }

    fun onBusquedaChange(nuevaBusqueda: String) {
        _uiState.update { it.copy(busqueda = nuevaBusqueda) }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeError = null, mensajeExito = null) }
    }

    fun sincronizarTiendas() {
        viewModelScope.launch {
            _uiState.update { it.copy(esCargando = true) }
            val exito = repository.sincronizarTiendas()
            _uiState.update {
                it.copy(
                    esCargando = false,
                    mensajeExito = if (exito) "Tiendas sincronizadas" else null,
                    mensajeError = if (!exito) "Sin conexión al servidor" else null
                )
            }
        }
    }

    fun sincronizarProductos(tiendaId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(esCargando = true) }
            val exito = repository.sincronizarProductos(tiendaId)
            _uiState.update {
                it.copy(
                    esCargando = false,
                    mensajeExito = if (exito) "Productos sincronizados" else null,
                    mensajeError = if (!exito) "Sin conexión al servidor" else null
                )
            }
        }
    }

    suspend fun buscarPorCodigo(codigo: String, tiendaId: Int): ProductoEntity? {
        return repository.buscarPorCodigoYTienda(codigo, tiendaId)
    }

    suspend fun buscarPorCodigoGlobal(codigo: String): List<ProductoEntity> {
        return repository.buscarPorCodigo(codigo)
    }

    fun cargarDatosDePrueba() {
        viewModelScope.launch {
            // Insertar tiendas de prueba
            val tiendasPrueba = listOf(
                TiendaEntity(1, "Tienda Central Santiago", "TIENDA", "Av. Libertador Bernardo O'Higgins 1234", -33.4489, -70.6693),
                TiendaEntity(2, "Sucursal Providencia", "SUCURSAL", "Av. Providencia 2140", -33.4265, -70.6108),
                TiendaEntity(3, "Bodega Maipú", "BODEGA", "Camino a Melipilla 8900", -33.5105, -70.7575),
                TiendaEntity(4, "Sucursal Viña del Mar", "SUCURSAL", "Av. Valparaíso 456", -33.0153, -71.5509)
            )
            db.tiendaDao().insertarTiendas(tiendasPrueba)

            // Insertar productos de prueba para cada tienda
            val categorias = listOf("Electrónica", "Hogar", "Alimentos", "Vestuario", "Ferretería")
            val productosPrueba = mutableListOf<ProductoEntity>()
            var idCounter = 1

            for (tienda in tiendasPrueba) {
                productosPrueba.addAll(listOf(
                    ProductoEntity(idCounter++, "7801234567890", "ELEC-001", "Parlante Bluetooth Pro", "Electrónica", "Parlante portátil resistente al agua 20W", 29990.0, 45, 10, tienda.id),
                    ProductoEntity(idCounter++, "7801234567891", "ELEC-002", "Cargador USB-C Rápido", "Electrónica", "Cargador 65W con cable incluido", 15990.0, 120, 20, tienda.id),
                    ProductoEntity(idCounter++, "7809876543210", "HOG-001", "Set Sartenes Antiadherentes", "Hogar", "Set de 3 sartenes cerámica 20/24/28cm", 34990.0, 30, 5, tienda.id),
                    ProductoEntity(idCounter++, "7809876543211", "HOG-002", "Aspiradora Compacta 1200W", "Hogar", "Aspiradora ciclónica sin bolsa", 49990.0, 15, 3, tienda.id),
                    ProductoEntity(idCounter++, "7802222333444", "ALM-001", "Café Premium 1kg", "Alimentos", "Café molido tostado medio de origen", 8990.0, 200, 50, tienda.id),
                    ProductoEntity(idCounter++, "7802222333445", "ALM-002", "Aceite de Oliva Extra Virgen 500ml", "Alimentos", "Aceite prensado en frío primera cosecha", 6490.0, 85, 15, tienda.id),
                    ProductoEntity(idCounter++, "7803333444555", "VES-001", "Polera Algodón Orgánico", "Vestuario", "Polera unisex 100% algodón talla M", 12990.0, 60, 10, tienda.id),
                    ProductoEntity(idCounter++, "7803333444556", "FER-001", "Taladro Percutor 750W", "Ferretería", "Taladro con maletín y set de brocas", 39990.0, 2, 5, tienda.id),
                    ProductoEntity(idCounter++, "7804444555666", "FER-002", "Llave Francesa Ajustable 12\"", "Ferretería", "Llave de acero cromado vanadio", 9990.0, 25, 8, tienda.id),
                    ProductoEntity(idCounter++, "7805555666777", "ELEC-003", "Audífonos Inalámbricos ANC", "Electrónica", "Audífonos con cancelación de ruido activa", 44990.0, 8, 10, tienda.id)
                ))
            }
            db.productoDao().insertarProductos(productosPrueba)

            _uiState.update { it.copy(mensajeExito = "Datos de prueba cargados exitosamente") }
        }
    }
}
