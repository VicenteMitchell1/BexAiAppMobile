package com.bexai.inventario.data.repository

import com.bexai.inventario.data.local.dao.AlertaDao
import com.bexai.inventario.data.local.entity.AlertaEntity
import com.bexai.inventario.data.remote.BackendRealtimeHub
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.remote.RetrofitClient
import com.bexai.inventario.data.remote.ServerConfig
import com.bexai.inventario.data.remote.dto.AlertaRemoteDto
import com.bexai.inventario.data.remote.dto.AlertaResolverDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Instant

class AlertasRepository(
    private val alertaDao: AlertaDao
) {
    private fun api() = RetrofitClient.api
    private fun usaRemoto(): Boolean = ServerConfig.state.value.usaBackendRemoto

    fun listarAlertas(): Flow<List<AlertaEntity>> = combine(
        ServerConfig.state,
        BackendRealtimeHub.alertasRemotas,
        alertaDao.listarTodas()
    ) { cfg, remotas, locales ->
        if (cfg.usaBackendRemoto) remotas else locales
    }

    suspend fun crearAlerta(alerta: AlertaEntity): OperacionResultado<AlertaEntity> {
        val conFecha = alerta.copy(
            fechaAlerta = alerta.fechaAlerta.ifBlank { Instant.now().toString() }
        )
        if (!usaRemoto()) {
            return try {
                alertaDao.insertarAlerta(conFecha.copy(id = 0))
                OperacionResultado.Exito(conFecha, "Alerta registrada localmente")
            } catch (e: Exception) {
                OperacionResultado.Error("Error local: ${e.message}")
            }
        }

        return try {
            val resp = api().crearAlerta(AlertaRemoteDto.fromEntity(conFecha.copy(id = 0)))
            if (resp.isSuccessful && resp.body() != null) {
                val creada = resp.body()!!.toEntity()
                BackendRealtimeHub.sincronizarAhora()
                OperacionResultado.Exito(creada, "Alerta registrada en alertas-service")
            } else {
                OperacionResultado.Error(RetrofitClient.extraerMensajeError(resp))
            }
        } catch (e: Exception) {
            OperacionResultado.Error("Sin conexión con alertas-service: ${e.message}")
        }
    }

    suspend fun cambiarEstadoResuelta(alerta: AlertaEntity, resuelta: Boolean): OperacionResultado<AlertaEntity> {
        if (!usaRemoto()) {
            return try {
                val actualizada = alerta.copy(resuelta = resuelta)
                alertaDao.actualizarAlerta(actualizada)
                OperacionResultado.Exito(actualizada, "Estado de alerta actualizado")
            } catch (e: Exception) {
                OperacionResultado.Error("Error local: ${e.message}")
            }
        }

        return try {
            val resp = api().cambiarEstadoAlerta(alerta.id, AlertaResolverDto(resuelta))
            if (resp.isSuccessful && resp.body() != null) {
                val actualizada = resp.body()!!.toEntity()
                BackendRealtimeHub.sincronizarAhora()
                OperacionResultado.Exito(
                    actualizada,
                    if (resuelta) "Alerta marcada como resuelta" else "Alerta reabierta"
                )
            } else {
                OperacionResultado.Error(RetrofitClient.extraerMensajeError(resp))
            }
        } catch (e: Exception) {
            OperacionResultado.Error("Sin conexión con alertas-service: ${e.message}")
        }
    }

    suspend fun eliminarAlerta(alerta: AlertaEntity): OperacionResultado<Unit> {
        if (!usaRemoto()) {
            return try {
                alertaDao.eliminarAlerta(alerta)
                OperacionResultado.Exito(Unit, "Alerta eliminada localmente")
            } catch (e: Exception) {
                OperacionResultado.Error("Error local: ${e.message}")
            }
        }

        return try {
            val resp = api().eliminarAlerta(alerta.id)
            if (resp.isSuccessful) {
                BackendRealtimeHub.sincronizarAhora()
                OperacionResultado.Exito(Unit, "Alerta eliminada de alertas-service")
            } else {
                OperacionResultado.Error(RetrofitClient.extraerMensajeError(resp))
            }
        } catch (e: Exception) {
            OperacionResultado.Error("Sin conexión con alertas-service: ${e.message}")
        }
    }
}
