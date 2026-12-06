package com.bexai.inventario.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.inventario.data.local.AppDatabase
import com.bexai.inventario.data.local.entity.AlertaEntity
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.local.entity.TiendaEntity
import com.bexai.inventario.data.remote.BackendRealtimeHub
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.remote.ServerConfig
import com.bexai.inventario.data.remote.ServerConfigState
import com.bexai.inventario.data.repository.AlertasRepository
import com.bexai.inventario.data.repository.IAlertasRepository
import com.bexai.inventario.data.repository.IInventarioRepository
import com.bexai.inventario.data.repository.InventarioRepository
import com.bexai.inventario.domain.validation.AlertaValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AlertaFormState(
    val visible: Boolean = false,
    val productoId: String = "",
    val nombreProducto: String = "",
    val tiendaId: String = "1",
    val stockActual: String = "0",
    val stockMinimo: String = "5",
    val errorProductoId: String? = null,
    val errorNombreProducto: String? = null,
    val errorTiendaId: String? = null,
    val errorStockActual: String? = null,
    val errorStockMinimo: String? = null
)

data class AlertasUiState(
    val soloActivas: Boolean = true,
    val esCargando: Boolean = false,
    val mensajeExito: String? = null,
    val mensajeError: String? = null,
    val formAlerta: AlertaFormState = AlertaFormState()
)

class AlertasViewModel(
    application: Application,
    private val alertasRepo: IAlertasRepository,
    invRepo: IInventarioRepository,
    private val serverConfig: StateFlow<ServerConfigState> = ServerConfig.state,
    private val syncCoordinator: suspend () -> Boolean = { BackendRealtimeHub.sincronizarAhora() }
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        alertasRepo = AlertasRepository(AppDatabase.getDatabase(application).alertaDao()),
        invRepo = AppDatabase.getDatabase(application).let {
            InventarioRepository(it.productoDao(), it.tiendaDao())
        }
    )

    private val _uiState = MutableStateFlow(AlertasUiState())
    val uiState: StateFlow<AlertasUiState> = _uiState.asStateFlow()

    val tiendas: StateFlow<List<TiendaEntity>> = invRepo.listarTiendas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val productosConQuiebre: StateFlow<List<ProductoEntity>> = invRepo.productosConQuiebre()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val todasLasAlertas = alertasRepo.listarAlertas()

    val alertasVisibles: StateFlow<List<AlertaEntity>> = combine(
        todasLasAlertas,
        _uiState
    ) { lista, state ->
        if (state.soloActivas) lista.filter { !it.resuelta } else lista
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleSoloActivas(soloActivas: Boolean) {
        _uiState.update { it.copy(soloActivas = soloActivas) }
    }

    fun refrescarAlertas() {
        if (!serverConfig.value.usaBackendRemoto) return
        viewModelScope.launch {
            _uiState.update { it.copy(esCargando = true) }
            val ok = syncCoordinator()
            _uiState.update {
                it.copy(
                    esCargando = false,
                    mensajeError = if (!ok) "No se pudo sincronizar alertas" else null
                )
            }
        }
    }

    fun limpiarMensajes() {
        _uiState.update { it.copy(mensajeExito = null, mensajeError = null) }
    }

    fun abrirDialogoCrearAlerta() {
        _uiState.update { it.copy(formAlerta = AlertaFormState(visible = true)) }
    }

    fun cerrarDialogoAlerta() {
        _uiState.update { it.copy(formAlerta = AlertaFormState()) }
    }

    fun onProductoIdChange(v: String) = updateForm { copy(productoId = v, errorProductoId = null) }
    fun onNombreProductoChange(v: String) = updateForm { copy(nombreProducto = v, errorNombreProducto = null) }
    fun onTiendaIdChange(v: String) = updateForm { copy(tiendaId = v, errorTiendaId = null) }
    fun onStockActualChange(v: String) = updateForm { copy(stockActual = v, errorStockActual = null) }
    fun onStockMinimoChange(v: String) = updateForm { copy(stockMinimo = v, errorStockMinimo = null) }

    private inline fun updateForm(transform: AlertaFormState.() -> AlertaFormState) {
        _uiState.update { it.copy(formAlerta = it.formAlerta.transform()) }
    }

    fun crearAlerta() {
        val form = _uiState.value.formAlerta
        val valRes = AlertaValidator.validar(
            productoIdTexto = form.productoId,
            nombreProducto = form.nombreProducto,
            tiendaIdTexto = form.tiendaId,
            stockActualTexto = form.stockActual,
            stockMinimoTexto = form.stockMinimo
        )
        if (!valRes.esValido) {
            _uiState.update {
                it.copy(
                    formAlerta = form.copy(
                        errorProductoId = valRes.errorProductoId,
                        errorNombreProducto = valRes.errorNombreProducto,
                        errorTiendaId = valRes.errorTiendaId,
                        errorStockActual = valRes.errorStockActual,
                        errorStockMinimo = valRes.errorStockMinimo
                    )
                )
            }
            return
        }

        val entidad = AlertaEntity(
            productoId = valRes.productoId!!,
            nombreProducto = form.nombreProducto.trim(),
            tiendaId = valRes.tiendaId!!,
            stockActual = valRes.stockActual!!,
            stockMinimo = valRes.stockMinimo!!,
            fechaAlerta = "",
            resuelta = false
        )

        viewModelScope.launch {
            _uiState.update { it.copy(esCargando = true) }
            when (val res = alertasRepo.crearAlerta(entidad)) {
                is OperacionResultado.Exito -> {
                    _uiState.update {
                        it.copy(
                            esCargando = false,
                            formAlerta = AlertaFormState(),
                            mensajeExito = res.mensaje
                        )
                    }
                }
                is OperacionResultado.Error -> {
                    _uiState.update { it.copy(esCargando = false, mensajeError = res.mensaje) }
                }
            }
        }
    }

    fun cambiarEstadoResuelta(alerta: AlertaEntity, resuelta: Boolean) {
        viewModelScope.launch {
            when (val res = alertasRepo.cambiarEstadoResuelta(alerta, resuelta)) {
                is OperacionResultado.Exito -> {
                    _uiState.update { it.copy(mensajeExito = res.mensaje) }
                }
                is OperacionResultado.Error -> {
                    _uiState.update { it.copy(mensajeError = res.mensaje) }
                }
            }
        }
    }

    fun eliminarAlerta(alerta: AlertaEntity) {
        viewModelScope.launch {
            when (val res = alertasRepo.eliminarAlerta(alerta)) {
                is OperacionResultado.Exito -> {
                    _uiState.update { it.copy(mensajeExito = res.mensaje) }
                }
                is OperacionResultado.Error -> {
                    _uiState.update { it.copy(mensajeError = res.mensaje) }
                }
            }
        }
    }
}
