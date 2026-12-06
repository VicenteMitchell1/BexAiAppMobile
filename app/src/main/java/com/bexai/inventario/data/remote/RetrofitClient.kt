package com.bexai.inventario.data.remote

import com.bexai.inventario.data.remote.dto.ApiErrorDto
import com.google.gson.Gson
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    private val gson = Gson()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    private var cachedUrl: String? = null

    @Volatile
    private var cachedApi: BexAiApiService? = null

    val api: BexAiApiService
        get() = getApiForUrl(ServerConfig.state.value.baseUrl)

    fun getApiForUrl(rawUrl: String): BexAiApiService {
        val urlNormalizada = ServerConfig.normalizarUrl(rawUrl)
        val existing = cachedApi
        if (existing != null && cachedUrl == urlNormalizada) {
            return existing
        }

        return synchronized(this) {
            val recheck = cachedApi
            if (recheck != null && cachedUrl == urlNormalizada) {
                recheck
            } else {
                val created = Retrofit.Builder()
                    .baseUrl(urlNormalizada)
                    .client(httpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(BexAiApiService::class.java)
                cachedUrl = urlNormalizada
                cachedApi = created
                created
            }
        }
    }

    fun extraerMensajeError(response: Response<*>): String {
        return try {
            val raw = response.errorBody()?.string()
            if (!raw.isNullOrBlank()) {
                val parsed = gson.fromJson(raw, ApiErrorDto::class.java)
                parsed?.message?.takeIf { it.isNotBlank() } ?: "Error HTTP ${response.code()}"
            } else {
                "Error HTTP ${response.code()}"
            }
        } catch (_: Exception) {
            "Error HTTP ${response.code()}"
        }
    }
}
