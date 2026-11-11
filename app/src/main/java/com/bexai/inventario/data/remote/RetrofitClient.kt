package com.bexai.inventario.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    // 10.0.2.2 es el alias localhost del emulador Android hacia el backend Spring Boot local
    private const val BASE_URL = "http://10.0.2.2:8080/api/"

    val api: BexAiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BexAiApiService::class.java)
    }
}
