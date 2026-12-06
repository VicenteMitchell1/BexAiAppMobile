package com.bexai.inventario.data.remote

import android.util.Log
import com.bexai.inventario.data.local.entity.AlertaEntity
import com.bexai.inventario.data.local.entity.MovimientoEntity
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.local.entity.TiendaEntity
import com.bexai.inventario.data.remote.dto.GatewayHealthDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed class OperacionResultado<out T> {
    data class Exito<T>(val datos: T, val mensaje: String = "") : OperacionResultado<T>()
    data class Error(val mensaje: String) : OperacionResultado<Nothing>()
}

object BackendRealtimeHub {

    private const val TAG = "BackendRealtimeHub"
    private const val POLL_INTERVAL_MS = 4000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    private var pollingJob: Job? = null

    private val _tiendasRemotas = MutableStateFlow<List<TiendaEntity>>(emptyList())
    val tiendasRemotas: StateFlow<List<TiendaEntity>> = _tiendasRemotas.asStateFlow()

    private val _productosRemotos = MutableStateFlow<List<ProductoEntity>>(emptyList())
    val productosRemotos: StateFlow<List<ProductoEntity>> = _productosRemotos.asStateFlow()

    private val _movimientosRemotos = MutableStateFlow<List<MovimientoEntity>>(emptyList())
    val movimientosRemotos: StateFlow<List<MovimientoEntity>> = _movimientosRemotos.asStateFlow()

    private val _alertasRemotas = MutableStateFlow<List<AlertaEntity>>(emptyList())
    val alertasRemotas: StateFlow<List<AlertaEntity>> = _alertasRemotas.asStateFlow()

    private val _saludGateway = MutableStateFlow<GatewayHealthDto?>(null)
    val saludGateway: StateFlow<GatewayHealthDto?> = _saludGateway.asStateFlow()

    private val _ultimaSincronizacionMs = MutableStateFlow(0L)
    val ultimaSincronizacionMs: StateFlow<Long> = _ultimaSincronizacionMs.asStateFlow()

    fun iniciarPollingTiempoReal() {
        if (pollingJob?.isActive == true) return
        pollingJob = scope.launch {
            while (isActive) {
                val cfg = ServerConfig.state.value
                if (cfg.usaBackendRemoto && cfg.syncTiempoReal) {
                    sincronizarAhora()
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    fun limpiarDatosRemotos() {
        _tiendasRemotas.value = emptyList()
        _productosRemotos.value = emptyList()
        _movimientosRemotos.value = emptyList()
        _alertasRemotas.value = emptyList()
        _saludGateway.value = null
        ServerConfig.reportarEstadoConexion(false, null)
    }

    suspend fun probarSalud(urlPersonalizada: String? = null): OperacionResultado<GatewayHealthDto> {
        return try {
            val api = if (urlPersonalizada != null) {
                RetrofitClient.getApiForUrl(urlPersonalizada)
            } else {
                RetrofitClient.api
            }
            val resp = api.verificarSalud()
            if (resp.isSuccessful && resp.body() != null) {
                val body = resp.body()!!
                if (urlPersonalizada == null) {
                    _saludGateway.value = body
                    ServerConfig.reportarEstadoConexion(true)
                }
                OperacionResultado.Exito(body, "Conexión verificada")
            } else {
                val msg = RetrofitClient.extraerMensajeError(resp)
                if (urlPersonalizada == null) {
                    ServerConfig.reportarEstadoConexion(false, msg)
                }
                OperacionResultado.Error(msg)
            }
        } catch (e: Exception) {
            val msg = "No se pudo conectar: ${e.message ?: "servidor inalcanzable"}"
            if (urlPersonalizada == null) {
                ServerConfig.reportarEstadoConexion(false, msg)
            }
            OperacionResultado.Error(msg)
        }
    }

    suspend fun sincronizarAhora(): Boolean {
        if (!ServerConfig.state.value.usaBackendRemoto) return false

        return syncMutex.withLock {
            try {
                val api = RetrofitClient.api
                coroutineScope {
                    val tiendasDeferred = async { runCatching { api.listarTiendas() }.getOrNull() }
                    val productosDeferred = async { runCatching { api.listarTodosProductos() }.getOrNull() }
                    val movimientosDeferred = async { runCatching { api.listarMovimientos() }.getOrNull() }
                    val alertasDeferred = async { runCatching { api.listarAlertas(soloActivas = false) }.getOrNull() }
                    val healthDeferred = async { runCatching { api.verificarSalud() }.getOrNull() }

                    val tiendasResp = tiendasDeferred.await()
                    val productosResp = productosDeferred.await()
                    val movimientosResp = movimientosDeferred.await()
                    val alertasResp = alertasDeferred.await()
                    val healthResp = healthDeferred.await()

                    var huboExito = false

                    if (tiendasResp != null && tiendasResp.isSuccessful && tiendasResp.body() != null) {
                        _tiendasRemotas.value = tiendasResp.body()!!.map { it.toEntity() }
                        huboExito = true
                    }
                    if (productosResp != null && productosResp.isSuccessful && productosResp.body() != null) {
                        _productosRemotos.value = productosResp.body()!!.map { it.toEntity() }
                        huboExito = true
                    }
                    if (movimientosResp != null && movimientosResp.isSuccessful && movimientosResp.body() != null) {
                        _movimientosRemotos.value = movimientosResp.body()!!.map { it.toEntity() }
                        huboExito = true
                    }
                    if (alertasResp != null && alertasResp.isSuccessful && alertasResp.body() != null) {
                        _alertasRemotas.value = alertasResp.body()!!.map { it.toEntity() }
                        huboExito = true
                    }
                    if (healthResp != null && healthResp.isSuccessful && healthResp.body() != null) {
                        _saludGateway.value = healthResp.body()
                        huboExito = true
                    }

                    if (huboExito) {
                        _ultimaSincronizacionMs.value = System.currentTimeMillis()
                        ServerConfig.reportarEstadoConexion(true)
                        true
                    } else {
                        ServerConfig.reportarEstadoConexion(false, "Sin respuesta del API Gateway")
                        false
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error sincronizando en tiempo real: ${e.message}")
                ServerConfig.reportarEstadoConexion(false, e.message ?: "Error de red")
                false
            }
        }
    }
}
