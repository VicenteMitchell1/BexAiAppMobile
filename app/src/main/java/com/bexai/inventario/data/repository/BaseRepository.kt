package com.bexai.inventario.data.repository

import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.remote.RetrofitClient
import retrofit2.Response

/**
 * Clase base abstracta para los repositorios del sistema BexAI.
 * Centraliza el manejo polimórfico de operaciones locales vs remotas y extracción de errores HTTP.
 */
abstract class BaseRepository(
    val nombreModulo: String,
    private val usaRemotoProvider: () -> Boolean = { false }
) {
    protected fun estaModoRemoto(): Boolean = usaRemotoProvider()

    protected open fun registrarError(detalle: String) {
        // Gancho polimórfico para logging seguro en Android y pruebas JVM
    }

    protected suspend fun <R, D> ejecutarLlamadaRemota(
        servicioNombre: String,
        llamada: suspend () -> Response<R>,
        onExito: suspend (R) -> Pair<D, String>
    ): OperacionResultado<D> {
        return try {
            val resp = llamada()
            val body = resp.body()
            if (resp.isSuccessful && body != null) {
                val (datos, mensaje) = onExito(body)
                OperacionResultado.Exito(datos, mensaje)
            } else {
                OperacionResultado.Error(RetrofitClient.extraerMensajeError(resp))
            }
        } catch (e: Exception) {
            val msg = "Sin conexión con $servicioNombre: ${e.message}"
            registrarError(msg)
            OperacionResultado.Error(msg)
        }
    }

    protected suspend fun <D> ejecutarLlamadaLocal(
        bloque: suspend () -> Pair<D, String>
    ): OperacionResultado<D> {
        return try {
            val (datos, mensaje) = bloque()
            OperacionResultado.Exito(datos, mensaje)
        } catch (e: Exception) {
            val msg = "Error local ($nombreModulo): ${e.message}"
            registrarError(msg)
            OperacionResultado.Error(msg)
        }
    }
}
