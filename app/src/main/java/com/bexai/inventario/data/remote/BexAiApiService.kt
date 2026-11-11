package com.bexai.inventario.data.remote

import com.bexai.inventario.data.local.entity.AlertaEntity
import com.bexai.inventario.data.local.entity.MovimientoEntity
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.local.entity.TiendaEntity
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface BexAiApiService {

    // Catálogo y Sincronización
    @GET("tiendas")
    suspend fun listarTiendas(): Response<List<TiendaEntity>>

    @GET("productos/tienda/{tiendaId}")
    suspend fun listarProductosPorTienda(@Path("tiendaId") tiendaId: Int): Response<List<ProductoEntity>>

    @GET("productos/buscar")
    suspend fun buscarProductoPorCodigo(
        @Query("codigoBarras") codigo: String,
        @Query("tiendaId") tiendaId: Int
    ): Response<ProductoEntity>

    // Movimientos
    @POST("movimientos/registrar")
    suspend fun registrarMovimiento(@Body movimiento: MovimientoEntity): Response<MovimientoEntity>

    @GET("movimientos/auditoria/{tiendaId}")
    suspend fun obtenerAuditoria(@Path("tiendaId") tiendaId: Int): Response<List<MovimientoEntity>>

    // Alertas
    @GET("alertas/quiebres")
    suspend fun listarAlertasQuiebre(): Response<List<AlertaEntity>>
}
