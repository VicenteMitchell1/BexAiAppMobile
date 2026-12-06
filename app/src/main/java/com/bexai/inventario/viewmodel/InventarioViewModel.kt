package com.bexai.inventario.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.inventario.data.local.AppDatabase
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.local.entity.TiendaEntity
import com.bexai.inventario.data.remote.BackendRealtimeHub
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.remote.ServerConfig
import com.bexai.inventario.data.remote.ServerConfigState
import com.bexai.inventario.data.repository.IInventarioRepository
import com.bexai.inventario.data.repository.InventarioRepository
import com.bexai.inventario.domain.validation.ProductoValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProductoFormState(
    val visible: Boolean = false,
    val esEdicion: Boolean = false,
    val idEditando: Int = 0,
    val codigoBarras: String = "",
    val codigoInterno: String = "",
    val nombre: String = "",
    val categoria: String = "",
    val descripcion: String = "",
    val precio: String = "",
    val stockActual: String = "",
    val stockMinimo: String = "",
    val tiendaId: Int = 1,
    val errorCodigoBarras: String? = null,
    val errorCodigoInterno: String? = null,
    val errorNombre: String? = null,
    val errorCategoria: String? = null,
    val errorPrecio: String? = null,
    val errorStockActual: String? = null,
    val errorStockMinimo: String? = null,
    val errorTienda: String? = null
)

data class InventarioUiState(
    val busqueda: String = "",
    val esCargando: Boolean = false,
    val mensajeError: String? = null,
    val mensajeExito: String? = null,
    val tiendaActivaId: Int = 0,
    val tiendaActivaNombre: String = "",
    val formProducto: ProductoFormState = ProductoFormState(),
    val productoPendienteEliminar: ProductoEntity? = null
)

class InventarioViewModel(
    application: Application,
    private val repository: IInventarioRepository,
    val serverConfig: StateFlow<ServerConfigState> = ServerConfig.state,
    private val syncCoordinator: suspend () -> Boolean = { BackendRealtimeHub.sincronizarAhora() },
    autoSyncOnInit: Boolean = true
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        repository = AppDatabase.getDatabase(application).let {
            InventarioRepository(it.productoDao(), it.tiendaDao())
        }
    )

    private val _uiState = MutableStateFlow(InventarioUiState())
    val uiState: StateFlow<InventarioUiState> = _uiState.asStateFlow()

    val tiendas: StateFlow<List<TiendaEntity>> = repository.listarTiendas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todosLosProductos: StateFlow<List<ProductoEntity>> = repository.listarTodosLosProductos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val productosFiltrados: StateFlow<List<ProductoEntity>> = combine(
        todosLosProductos,
        _uiState
    ) { productos, state ->
        ProductoValidator.filtrarProductos(
            productos = productos,
            tiendaId = state.tiendaActivaId,
            busqueda = state.busqueda
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val resultadosConsultaGlobal: StateFlow<List<ProductoEntity>> = combine(
        todosLosProductos,
        _uiState
    ) { productos, state ->
        if (state.busqueda.isBlank()) emptyList()
        else ProductoValidator.filtrarProductos(productos, tiendaId = 0, busqueda = state.busqueda)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val productosConQuiebre: StateFlow<List<ProductoEntity>> = repository.productosConQuiebre()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        if (autoSyncOnInit && serverConfig.value.usaBackendRemoto) {
            viewModelScope.launch {
                syncCoordinator()
            }
        }
    }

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
        sincronizarTodo("Catálogo y tiendas sincronizados en tiempo real")
    }

    fun sincronizarProductos(tiendaId: Int) {
        sincronizarTodo("Productos actualizados desde microservicios")
    }

    private fun sincronizarTodo(mensajeOk: String) {
        if (!serverConfig.value.usaBackendRemoto) {
            _uiState.update { it.copy(mensajeExito = "Modo local offline activo (Room)") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(esCargando = true) }
            val exito = syncCoordinator()
            _uiState.update {
                it.copy(
                    esCargando = false,
                    mensajeExito = if (exito) mensajeOk else null,
                    mensajeError = if (!exito) "Sin conexión con el servidor (${serverConfig.value.baseUrl})" else null
                )
            }
        }
    }

    // ---------- CRUD Productos (validación en ProductoValidator) ----------

    fun abrirDialogoCrearProducto() {
        val tiendaPorDefecto = _uiState.value.tiendaActivaId.takeIf { it > 0 }
            ?: tiendas.value.firstOrNull()?.id
            ?: 1
        _uiState.update {
            it.copy(
                formProducto = ProductoFormState(
                    visible = true,
                    esEdicion = false,
                    tiendaId = tiendaPorDefecto
                )
            )
        }
    }

    fun abrirDialogoEditarProducto(producto: ProductoEntity) {
        _uiState.update {
            it.copy(
                formProducto = ProductoFormState(
                    visible = true,
                    esEdicion = true,
                    idEditando = producto.id,
                    codigoBarras = producto.codigoBarras,
                    codigoInterno = producto.codigoInterno,
                    nombre = producto.nombre,
                    categoria = producto.categoria,
                    descripcion = producto.descripcion,
                    precio = producto.precio.toInt().toString(),
                    stockActual = producto.stockActual.toString(),
                    stockMinimo = producto.stockMinimo.toString(),
                    tiendaId = producto.tiendaId
                )
            )
        }
    }

    fun cerrarDialogoProducto() {
        _uiState.update { it.copy(formProducto = ProductoFormState()) }
    }

    fun onFormCodigoBarrasChange(v: String) = updateForm { copy(codigoBarras = v, errorCodigoBarras = null) }
    fun onFormCodigoInternoChange(v: String) = updateForm { copy(codigoInterno = v, errorCodigoInterno = null) }
    fun onFormNombreChange(v: String) = updateForm { copy(nombre = v, errorNombre = null) }
    fun onFormCategoriaChange(v: String) = updateForm { copy(categoria = v, errorCategoria = null) }
    fun onFormDescripcionChange(v: String) = updateForm { copy(descripcion = v) }
    fun onFormPrecioChange(v: String) = updateForm { copy(precio = v, errorPrecio = null) }
    fun onFormStockActualChange(v: String) = updateForm { copy(stockActual = v, errorStockActual = null) }
    fun onFormStockMinimoChange(v: String) = updateForm { copy(stockMinimo = v, errorStockMinimo = null) }
    fun onFormTiendaIdChange(id: Int) = updateForm { copy(tiendaId = id, errorTienda = null) }

    private inline fun updateForm(transform: ProductoFormState.() -> ProductoFormState) {
        _uiState.update { it.copy(formProducto = it.formProducto.transform()) }
    }

    fun guardarProducto() {
        val form = _uiState.value.formProducto
        val validacion = ProductoValidator.validar(
            codigoBarras = form.codigoBarras,
            codigoInterno = form.codigoInterno,
            nombre = form.nombre,
            categoria = form.categoria,
            precioTexto = form.precio,
            stockActualTexto = form.stockActual,
            stockMinimoTexto = form.stockMinimo,
            tiendaId = form.tiendaId
        )

        if (!validacion.esValido) {
            _uiState.update {
                it.copy(
                    formProducto = form.copy(
                        errorCodigoBarras = validacion.errorCodigoBarras,
                        errorCodigoInterno = validacion.errorCodigoInterno,
                        errorNombre = validacion.errorNombre,
                        errorCategoria = validacion.errorCategoria,
                        errorPrecio = validacion.errorPrecio,
                        errorStockActual = validacion.errorStockActual,
                        errorStockMinimo = validacion.errorStockMinimo,
                        errorTienda = validacion.errorTienda
                    )
                )
            }
            return
        }

        val entidad = ProductoEntity(
            id = if (form.esEdicion) form.idEditando else 0,
            codigoBarras = form.codigoBarras.trim(),
            codigoInterno = form.codigoInterno.trim().uppercase(),
            nombre = form.nombre.trim(),
            categoria = form.categoria.trim(),
            descripcion = form.descripcion.trim(),
            precio = validacion.precioNumerico!!,
            stockActual = validacion.stockActualNumerico!!,
            stockMinimo = validacion.stockMinimoNumerico!!,
            tiendaId = form.tiendaId
        )

        viewModelScope.launch {
            _uiState.update { it.copy(esCargando = true) }
            val res = if (form.esEdicion) {
                repository.actualizarProducto(entidad)
            } else {
                repository.crearProducto(entidad)
            }

            when (res) {
                is OperacionResultado.Exito -> {
                    _uiState.update {
                        it.copy(
                            esCargando = false,
                            formProducto = ProductoFormState(),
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

    fun solicitarEliminarProducto(producto: ProductoEntity) {
        _uiState.update { it.copy(productoPendienteEliminar = producto) }
    }

    fun cancelarEliminarProducto() {
        _uiState.update { it.copy(productoPendienteEliminar = null) }
    }

    fun confirmarEliminarProducto() {
        val producto = _uiState.value.productoPendienteEliminar ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(esCargando = true, productoPendienteEliminar = null) }
            when (val res = repository.eliminarProducto(producto)) {
                is OperacionResultado.Exito -> {
                    _uiState.update { it.copy(esCargando = false, mensajeExito = res.mensaje) }
                }
                is OperacionResultado.Error -> {
                    _uiState.update { it.copy(esCargando = false, mensajeError = res.mensaje) }
                }
            }
        }
    }

    fun cargarDatosDePrueba() {
        viewModelScope.launch {
            val tiendasPrueba = listOf(
                TiendaEntity(1, "Tienda Central Santiago", "TIENDA", "Av. Libertador Bernardo O'Higgins 1234", -33.4489, -70.6693),
                TiendaEntity(2, "Sucursal Providencia", "SUCURSAL", "Av. Providencia 2140", -33.4265, -70.6108),
                TiendaEntity(3, "Bodega Maipú", "BODEGA", "Camino a Melipilla 8900", -33.5105, -70.7575),
                TiendaEntity(4, "Sucursal Viña del Mar", "SUCURSAL", "Av. Valparaíso 456", -33.0153, -71.5509)
            )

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
            repository.cargarDatosDePrueba(tiendasPrueba, productosPrueba)

            _uiState.update { it.copy(mensajeExito = "Datos locales de prueba cargados en Room (sin interferir con el servidor)") }
        }
    }
}
