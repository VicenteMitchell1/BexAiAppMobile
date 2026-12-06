package com.bexai.inventario.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.inventario.data.remote.BackendRealtimeHub
import com.bexai.inventario.data.remote.ModoConexion
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.remote.ServerConfig
import com.bexai.inventario.data.remote.dto.GatewayHealthDto
import com.bexai.inventario.domain.validation.ServerConfigValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ServerConfigDialogState(
    val modo: ModoConexion = ServerConfig.state.value.modo,
    val urlTexto: String = ServerConfig.state.value.baseUrl,
    val syncTiempoReal: Boolean = ServerConfig.state.value.syncTiempoReal,
    val errorUrl: String? = null,
    val probando: Boolean = false,
    val resultadoPrueba: String? = null,
    val saludDetectada: GatewayHealthDto? = null,
    val guardadoExitoso: Boolean = false
)

class ServerConfigViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ServerConfigDialogState())
    val uiState: StateFlow<ServerConfigDialogState> = _uiState.asStateFlow()

    val configActiva = ServerConfig.state

    fun sincronizarDesdeConfigActual() {
        val actual = ServerConfig.state.value
        _uiState.value = ServerConfigDialogState(
            modo = actual.modo,
            urlTexto = actual.baseUrl,
            syncTiempoReal = actual.syncTiempoReal,
            saludDetectada = BackendRealtimeHub.saludGateway.value
        )
    }

    fun onModoSeleccionado(nuevoModo: ModoConexion) {
        val urlSugerida = when (nuevoModo) {
            ModoConexion.EMULADOR_LOCAL -> ServerConfig.DEFAULT_EMULATOR_URL
            ModoConexion.RED_LOCAL_WIFI -> {
                val actual = _uiState.value.urlTexto
                if (actual.contains("10.0.2.2") || actual.startsWith("https://")) ServerConfig.DEFAULT_LAN_URL else actual
            }
            ModoConexion.NUBE_CLOUD -> {
                val actual = _uiState.value.urlTexto
                if (actual.startsWith("https://")) actual else ServerConfig.DEFAULT_CLOUD_URL
            }
            ModoConexion.SOLO_LOCAL_OFFLINE -> _uiState.value.urlTexto
        }

        _uiState.update {
            it.copy(
                modo = nuevoModo,
                urlTexto = urlSugerida,
                errorUrl = null,
                resultadoPrueba = null
            )
        }
    }

    fun onUrlChange(nuevaUrl: String) {
        _uiState.update {
            it.copy(urlTexto = nuevaUrl, errorUrl = null, resultadoPrueba = null)
        }
    }

    fun onSyncTiempoRealChange(activo: Boolean) {
        _uiState.update { it.copy(syncTiempoReal = activo) }
    }

    fun probarConexion() {
        val estado = _uiState.value
        if (estado.modo == ModoConexion.SOLO_LOCAL_OFFLINE) {
            _uiState.update { it.copy(resultadoPrueba = "Modo Local Offline seleccionado (Room activo)") }
            return
        }
        val err = ServerConfigValidator.validarUrl(estado.modo, estado.urlTexto)
        if (err != null) {
            _uiState.update { it.copy(errorUrl = err) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(probando = true, resultadoPrueba = null, saludDetectada = null) }
            when (val res = BackendRealtimeHub.probarSalud(estado.urlTexto)) {
                is OperacionResultado.Exito -> {
                    _uiState.update {
                        it.copy(
                            probando = false,
                            saludDetectada = res.datos,
                            resultadoPrueba = "Conectado: Gateway ${res.datos.status ?: "UP"}"
                        )
                    }
                }
                is OperacionResultado.Error -> {
                    _uiState.update {
                        it.copy(
                            probando = false,
                            resultadoPrueba = "Error: ${res.mensaje}"
                        )
                    }
                }
            }
        }
    }

    fun guardarYConectar(onDone: () -> Unit) {
        val estado = _uiState.value
        val err = ServerConfigValidator.validarUrl(estado.modo, estado.urlTexto)
        if (err != null) {
            _uiState.update { it.copy(errorUrl = err) }
            return
        }

        ServerConfig.actualizarConfiguracion(
            modo = estado.modo,
            url = estado.urlTexto,
            syncTiempoReal = estado.syncTiempoReal
        )

        if (estado.modo == ModoConexion.SOLO_LOCAL_OFFLINE) {
            BackendRealtimeHub.limpiarDatosRemotos()
            onDone()
        } else {
            viewModelScope.launch {
                _uiState.update { it.copy(probando = true) }
                BackendRealtimeHub.sincronizarAhora()
                _uiState.update { it.copy(probando = false, guardadoExitoso = true) }
                onDone()
            }
        }
    }
}
