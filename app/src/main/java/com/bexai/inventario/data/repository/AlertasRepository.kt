package com.bexai.inventario.data.repository

import com.bexai.inventario.data.local.dao.AlertaDao
import com.bexai.inventario.data.local.entity.AlertaEntity
import com.bexai.inventario.data.remote.BackendRealtimeHub
import com.bexai.inventario.data.remote.BexAiApiService
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.remote.RetrofitClient
import com.bexai.inventario.data.remote.ServerConfig
import com.bexai.inventario.data.remote.ServerConfigState
import com.bexai.inventario.data.remote.dto.AlertaRemoteDto
import com.bexai.inventario.data.remote.dto.AlertaResolverDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import java.time.Instant

class AlertasRepository(
    private val alertaDao: AlertaDao,
    private val apiProvider: () -> BexAiApiService = { RetrofitClient.api },
    private val syncCoordinator: suspend () -> Boolean = { BackendRealtimeHub.sincronizarAhora() },
    private val serverStateFlow: StateFlow<ServerConfigState> = ServerConfig.state,
    private val alertasRemotasFlow: StateFlow<List<AlertaEntity>> = BackendRealtimeHub.alertasRemotas
) : BaseRepository(
    nombreModulo = "Alertas",
    usaRemotoProvider = { serverStateFlow.value.usaBackendRemoto }
), IAlertasRepository {

    override fun listarAlertas(): Flow<List<AlertaEntity>> = combine(
        serverStateFlow,
        alertasRemotasFlow,
        alertaDao.listarTodas()
    ) { cfg, remotas, locales ->
        if (cfg.usaBackendRemoto) remotas else locales
    }

    override suspend fun crearAlerta(alerta: AlertaEntity): OperacionResultado<AlertaEntity> {
        val conFecha = alerta.copy(
            fechaAlerta = alerta.fechaAlerta.ifBlank { Instant.now().toString() }
        )
        if (!estaModoRemoto()) {
            return ejecutarLlamadaLocal {
                alertaDao.insertarAlerta(conFecha.copy(id = 0))
                conFecha to "Alerta registrada localmente"
            }
        }

        return ejecutarLlamadaRemota(
            servicioNombre = "alertas-service",
            llamada = { apiProvider().crearAlerta(AlertaRemoteDto.fromEntity(conFecha.copy(id = 0))) },
            onExito = { dto ->
                syncCoordinator()
                dto.toEntity() to "Alerta registrada en alertas-service"
            }
        )
    }

    override suspend fun cambiarEstadoResuelta(
        alerta: AlertaEntity,
        resuelta: Boolean
    ): OperacionResultado<AlertaEntity> {
        if (!estaModoRemoto()) {
            return ejecutarLlamadaLocal {
                val actualizada = alerta.copy(resuelta = resuelta)
                alertaDao.actualizarAlerta(actualizada)
                actualizada to "Estado de alerta actualizado"
            }
        }

        return ejecutarLlamadaRemota(
            servicioNombre = "alertas-service",
            llamada = { apiProvider().cambiarEstadoAlerta(alerta.id, AlertaResolverDto(resuelta)) },
            onExito = { dto ->
                syncCoordinator()
                dto.toEntity() to if (resuelta) "Alerta marcada como resuelta" else "Alerta reabierta"
            }
        )
    }

    override suspend fun eliminarAlerta(alerta: AlertaEntity): OperacionResultado<Unit> {
        if (!estaModoRemoto()) {
            return ejecutarLlamadaLocal {
                alertaDao.eliminarAlerta(alerta)
                Unit to "Alerta eliminada localmente"
            }
        }

        return try {
            val resp = apiProvider().eliminarAlerta(alerta.id)
            if (resp.isSuccessful) {
                syncCoordinator()
                OperacionResultado.Exito(Unit, "Alerta eliminada de alertas-service")
            } else {
                OperacionResultado.Error(RetrofitClient.extraerMensajeError(resp))
            }
        } catch (e: Exception) {
            OperacionResultado.Error("Sin conexión con alertas-service: ${e.message}")
        }
    }
}
