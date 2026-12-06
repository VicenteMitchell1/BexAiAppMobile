package com.bexai.inventario.data.remote.external

import com.bexai.inventario.data.model.IndicadoresEconomicos
import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import java.util.concurrent.TimeUnit

data class IndicadorItemDto(
    val codigo: String? = null,
    val nombre: String? = null,
    @SerializedName("unidad_medida") val unidadMedida: String? = null,
    val fecha: String? = null,
    val valor: Double? = null
)

data class MindicadorResponseDto(
    val version: String? = null,
    val autor: String? = null,
    val fecha: String? = null,
    val uf: IndicadorItemDto? = null,
    val dolar: IndicadorItemDto? = null,
    val euro: IndicadorItemDto? = null
) {
    fun toDomain(): IndicadoresEconomicos? {
        val usd = dolar?.valor ?: return null
        val ufVal = uf?.valor ?: 0.0
        val eurVal = euro?.valor ?: 0.0
        val fechaTexto = (fecha ?: dolar.fecha ?: "").take(10)
        return IndicadoresEconomicos(
            dolarObservado = usd,
            ufValor = ufVal,
            euroValor = eurVal,
            fechaActualizacion = fechaTexto,
            fuente = autor ?: "mindicador.cl"
        )
    }
}

/**
 * Cliente Retrofit dedicado exclusivamente al consumo de la API pública externa mindicador.cl.
 * Completamente independiente de los microservicios propios de BexAI.
 */
interface IndicadoresApiService {
    @GET("api")
    suspend fun obtenerIndicadores(): Response<MindicadorResponseDto>
}

object IndicadoresRetrofitClient {
    const val BASE_URL = "https://mindicador.cl/"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    val api: IndicadoresApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(IndicadoresApiService::class.java)
    }
}
