package com.bexai.inventario.viewmodel

import android.app.Application
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.inventario.data.local.AppDatabase
import com.bexai.inventario.data.local.entity.MovimientoEntity
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.local.entity.TiendaEntity
import com.bexai.inventario.data.remote.BackendRealtimeHub
import com.bexai.inventario.data.remote.ServerConfig
import com.bexai.inventario.data.remote.ServerConfigState
import com.bexai.inventario.data.repository.InventarioRepository
import com.bexai.inventario.data.repository.MovimientosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class GerencialUiState(
    val esCargando: Boolean = false,
    val mensajeExito: String? = null,
    val mensajeError: String? = null,
    val rutaArchivoExportado: String? = null
)

class GerencialViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val invRepo = InventarioRepository(db.productoDao(), db.tiendaDao())
    private val movRepo = MovimientosRepository(db.movimientoDao(), db.productoDao(), db.alertaDao())

    private val _uiState = MutableStateFlow(GerencialUiState())
    val uiState: StateFlow<GerencialUiState> = _uiState.asStateFlow()

    val serverConfig: StateFlow<ServerConfigState> = ServerConfig.state

    val tiendas: StateFlow<List<TiendaEntity>> = invRepo.listarTiendas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val productosConQuiebre: StateFlow<List<ProductoEntity>> = invRepo.productosConQuiebre()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movimientosRecientes: StateFlow<List<MovimientoEntity>> = movRepo.listarRecientes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todosLosProductos: StateFlow<List<ProductoEntity>> = invRepo.listarTodosLosProductos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun refrescarAhora() {
        viewModelScope.launch {
            _uiState.update { it.copy(esCargando = true) }
            val ok = BackendRealtimeHub.sincronizarAhora()
            _uiState.update {
                it.copy(
                    esCargando = false,
                    mensajeExito = if (ok) "Datos gerenciales actualizados" else null,
                    mensajeError = if (!ok && ServerConfig.state.value.usaBackendRemoto) "No se pudo conectar al servidor" else null
                )
            }
        }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeExito = null, mensajeError = null, rutaArchivoExportado = null) }
    }

    fun exportarReporteCSV() {
        viewModelScope.launch {
            _uiState.update { it.copy(esCargando = true) }

            try {
                val productos = todosLosProductos.value
                val ahora = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
                val nombreArchivo = "BexAI_Inventario_$ahora.csv"

                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val archivo = File(downloadsDir, nombreArchivo)

                val sb = StringBuilder()
                sb.appendLine("ID,Código Barras,Código Interno,Nombre,Categoría,Precio,Stock Actual,Stock Mínimo,Tienda ID")
                for (p in productos) {
                    sb.appendLine("${p.id},${p.codigoBarras},${p.codigoInterno},\"${p.nombre}\",${p.categoria},${p.precio},${p.stockActual},${p.stockMinimo},${p.tiendaId}")
                }

                archivo.writeText(sb.toString(), Charsets.UTF_8)

                _uiState.update {
                    it.copy(
                        esCargando = false,
                        mensajeExito = "Reporte exportado exitosamente",
                        rutaArchivoExportado = archivo.absolutePath
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        esCargando = false,
                        mensajeError = "Error al exportar: ${e.message}"
                    )
                }
            }
        }
    }
}
