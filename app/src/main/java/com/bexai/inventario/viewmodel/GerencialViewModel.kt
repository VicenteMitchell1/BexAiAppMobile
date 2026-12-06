package com.bexai.inventario.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.inventario.data.local.AppDatabase
import com.bexai.inventario.data.local.IReporteExporter
import com.bexai.inventario.data.local.MediaStoreReporteExporter
import com.bexai.inventario.data.local.entity.MovimientoEntity
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.local.entity.TiendaEntity
import com.bexai.inventario.data.model.IndicadoresEconomicos
import com.bexai.inventario.data.remote.BackendRealtimeHub
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.remote.ServerConfig
import com.bexai.inventario.data.remote.ServerConfigState
import com.bexai.inventario.data.repository.IIndicadoresRepository
import com.bexai.inventario.data.repository.IInventarioRepository
import com.bexai.inventario.data.repository.IMovimientosRepository
import com.bexai.inventario.data.repository.IndicadoresRepository
import com.bexai.inventario.data.repository.InventarioRepository
import com.bexai.inventario.data.repository.MovimientosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class GerencialUiState(
    val esCargando: Boolean = false,
    val mensajeExito: String? = null,
    val mensajeError: String? = null,
    val rutaArchivoExportado: String? = null,
    val indicadoresExternos: IndicadoresEconomicos? = null,
    val cargandoIndicadores: Boolean = false,
    val errorIndicadores: String? = null
)

class GerencialViewModel(
    application: Application,
    invRepo: IInventarioRepository,
    movRepo: IMovimientosRepository,
    private val indicadoresRepo: IIndicadoresRepository = IndicadoresRepository(),
    private val reporteExporter: IReporteExporter = MediaStoreReporteExporter(application),
    val serverConfig: StateFlow<ServerConfigState> = ServerConfig.state,
    private val syncCoordinator: suspend () -> Boolean = { BackendRealtimeHub.sincronizarAhora() },
    cargarIndicadoresAlInicio: Boolean = true
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        invRepo = AppDatabase.getDatabase(application).let {
            InventarioRepository(it.productoDao(), it.tiendaDao())
        },
        movRepo = AppDatabase.getDatabase(application).let {
            MovimientosRepository(it.movimientoDao(), it.productoDao(), it.alertaDao())
        }
    )

    private val _uiState = MutableStateFlow(GerencialUiState())
    val uiState: StateFlow<GerencialUiState> = _uiState.asStateFlow()

    val tiendas: StateFlow<List<TiendaEntity>> = invRepo.listarTiendas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val productosConQuiebre: StateFlow<List<ProductoEntity>> = invRepo.productosConQuiebre()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movimientosRecientes: StateFlow<List<MovimientoEntity>> = movRepo.listarRecientes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todosLosProductos: StateFlow<List<ProductoEntity>> = invRepo.listarTodosLosProductos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        if (cargarIndicadoresAlInicio) {
            cargarIndicadoresExternos()
        }
    }

    fun cargarIndicadoresExternos() {
        viewModelScope.launch {
            _uiState.update { it.copy(cargandoIndicadores = true, errorIndicadores = null) }
            when (val res = indicadoresRepo.obtenerIndicadoresDelDia()) {
                is OperacionResultado.Exito -> {
                    _uiState.update {
                        it.copy(
                            cargandoIndicadores = false,
                            indicadoresExternos = res.datos,
                            errorIndicadores = null
                        )
                    }
                }
                is OperacionResultado.Error -> {
                    _uiState.update {
                        it.copy(
                            cargandoIndicadores = false,
                            errorIndicadores = res.mensaje
                        )
                    }
                }
            }
        }
    }

    fun refrescarAhora() {
        viewModelScope.launch {
            _uiState.update { it.copy(esCargando = true) }
            val ok = syncCoordinator()
            cargarIndicadoresExternos()
            _uiState.update {
                it.copy(
                    esCargando = false,
                    mensajeExito = if (ok) "Datos gerenciales actualizados" else null,
                    mensajeError = if (!ok && serverConfig.value.usaBackendRemoto) "No se pudo conectar al servidor" else null
                )
            }
        }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeExito = null, mensajeError = null, rutaArchivoExportado = null) }
    }

    fun construirContenidoCsv(productos: List<ProductoEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("ID,Código Barras,Código Interno,Nombre,Categoría,Precio,Stock Actual,Stock Mínimo,Tienda ID")
        for (p in productos) {
            sb.appendLine("${p.id},${p.codigoBarras},${p.codigoInterno},\"${p.nombre}\",${p.categoria},${p.precio},${p.stockActual},${p.stockMinimo},${p.tiendaId}")
        }
        return sb.toString()
    }

    fun exportarReporteCSV(productosExplicitos: List<ProductoEntity>? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(esCargando = true) }

            val productos = productosExplicitos ?: todosLosProductos.value
            val ahora = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
            val nombreArchivo = "BexAI_Inventario_$ahora.csv"
            val contenido = construirContenidoCsv(productos)

            val resultado = reporteExporter.exportarCsv(nombreArchivo, contenido)
            resultado.onSuccess { ruta ->
                _uiState.update {
                    it.copy(
                        esCargando = false,
                        mensajeExito = "Reporte exportado exitosamente",
                        rutaArchivoExportado = ruta
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        esCargando = false,
                        mensajeError = "Error al exportar: ${err.message}"
                    )
                }
            }
        }
    }
}
