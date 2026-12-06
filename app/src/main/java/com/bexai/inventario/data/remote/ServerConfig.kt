package com.bexai.inventario.data.remote

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ModoConexion(val titulo: String, val descripcion: String) {
    EMULADOR_LOCAL("Local (Emulador Android)", "Conecta a microservicios locales en 10.0.2.2:8080"),
    RED_LOCAL_WIFI("Local (Celular en Wi-Fi)", "Conecta por IP local de tu PC (ej. 192.168.x.x:8080)"),
    NUBE_CLOUD("Nube (Railway / Render / Supabase)", "Conecta vía HTTPS al gateway desplegado en la nube"),
    SOLO_LOCAL_OFFLINE("Solo Local (Offline Room)", "Usa únicamente la base de datos local sin sincronizar")
}

data class ServerConfigState(
    val modo: ModoConexion = ModoConexion.EMULADOR_LOCAL,
    val baseUrl: String = ServerConfig.DEFAULT_EMULATOR_URL,
    val syncTiempoReal: Boolean = true,
    val conectadoBackend: Boolean = false,
    val ultimoErrorConexion: String? = null
) {
    val usaBackendRemoto: Boolean
        get() = modo != ModoConexion.SOLO_LOCAL_OFFLINE
}

object ServerConfig {
    const val DEFAULT_EMULATOR_URL = "http://10.0.2.2:8080/api/"
    const val DEFAULT_LAN_URL = "http://192.168.1.100:8080/api/"
    const val DEFAULT_CLOUD_URL = "https://bexai-api-gateway.onrender.com/api/"

    private const val PREFS_NAME = "bexai_server_prefs"
    private const val KEY_MODO = "modo_conexion"
    private const val KEY_URL = "base_url"
    private const val KEY_REALTIME = "sync_tiempo_real"

    private var prefs: SharedPreferences? = null

    private val _state = MutableStateFlow(ServerConfigState())
    val state: StateFlow<ServerConfigState> = _state.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp

        val modoNombre = sp.getString(KEY_MODO, ModoConexion.EMULADOR_LOCAL.name)
        val modo = runCatching { ModoConexion.valueOf(modoNombre ?: ModoConexion.EMULADOR_LOCAL.name) }
            .getOrDefault(ModoConexion.EMULADOR_LOCAL)
        val savedUrl = sp.getString(KEY_URL, DEFAULT_EMULATOR_URL) ?: DEFAULT_EMULATOR_URL
        val realtime = sp.getBoolean(KEY_REALTIME, true)

        _state.value = ServerConfigState(
            modo = modo,
            baseUrl = normalizarUrl(savedUrl),
            syncTiempoReal = realtime
        )
    }

    fun actualizarConfiguracion(modo: ModoConexion, url: String, syncTiempoReal: Boolean) {
        val urlNormalizada = if (modo == ModoConexion.SOLO_LOCAL_OFFLINE) {
            _state.value.baseUrl
        } else {
            normalizarUrl(url)
        }

        prefs?.edit()
            ?.putString(KEY_MODO, modo.name)
            ?.putString(KEY_URL, urlNormalizada)
            ?.putBoolean(KEY_REALTIME, syncTiempoReal)
            ?.apply()

        _state.update {
            it.copy(
                modo = modo,
                baseUrl = urlNormalizada,
                syncTiempoReal = syncTiempoReal,
                ultimoErrorConexion = null
            )
        }
    }

    fun reportarEstadoConexion(conectado: Boolean, error: String? = null) {
        _state.update {
            it.copy(
                conectadoBackend = conectado,
                ultimoErrorConexion = if (conectado) null else error
            )
        }
    }

    fun normalizarUrl(rawUrl: String): String {
        val limpia = rawUrl.trim()
        if (limpia.isBlank()) return DEFAULT_EMULATOR_URL
        val conApi = if (limpia.endsWith("/api") || limpia.endsWith("/api/")) {
            limpia
        } else {
            "${limpia.trimEnd('/')}/api/"
        }
        return if (conApi.endsWith("/")) conApi else "$conApi/"
    }
}
