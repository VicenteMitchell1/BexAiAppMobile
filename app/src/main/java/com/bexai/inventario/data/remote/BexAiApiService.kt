package com.bexai.inventario.data.remote

import com.bexai.inventario.data.remote.dto.AlertaRemoteDto
import com.bexai.inventario.data.remote.dto.AlertaResolverDto
import com.bexai.inventario.data.remote.dto.GatewayHealthDto
import com.bexai.inventario.data.remote.dto.MovimientoRemoteDto
import com.bexai.inventario.data.remote.dto.ObservacionesPatchDto
import com.bexai.inventario.data.remote.dto.ProductoRemoteDto
import com.bexai.inventario.data.remote.dto.StockPatchDto
import com.bexai.inventario.data.remote.dto.TiendaRemoteDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface BexAiApiService {

    // Salud del API Gateway y Microservicios
    @GET("health")
    suspend fun verificarSalud(): Response<GatewayHealthDto>

    // Microservicio Catálogo - Tiendas
    @GET("tiendas")
    suspend fun listarTiendas(): Response<List<TiendaRemoteDto>>

    @POST("tiendas")
    suspend fun crearTienda(@Body tienda: TiendaRemoteDto): Response<TiendaRemoteDto>

    @PUT("tiendas/{id}")
    suspend fun actualizarTienda(@Path("id") id: Int, @Body tienda: TiendaRemoteDto): Response<TiendaRemoteDto>

    @DELETE("tiendas/{id}")
    suspend fun eliminarTienda(@Path("id") id: Int): Response<Unit>

    // Microservicio Catálogo - Productos (CRUD completo)
    @GET("productos")
    suspend fun listarTodosProductos(): Response<List<ProductoRemoteDto>>

    @GET("productos/tienda/{tiendaId}")
    suspend fun listarProductosPorTienda(@Path("tiendaId") tiendaId: Int): Response<List<ProductoRemoteDto>>

    @GET("productos/buscar")
    suspend fun buscarProductoPorCodigo(
        @Query("codigoBarras") codigo: String,
        @Query("tiendaId") tiendaId: Int = 0
    ): Response<ProductoRemoteDto>

    @GET("productos/quiebres")
    suspend fun listarQuiebresCatalogo(): Response<List<ProductoRemoteDto>>

    @POST("productos")
    suspend fun crearProducto(@Body producto: ProductoRemoteDto): Response<ProductoRemoteDto>

    @PUT("productos/{id}")
    suspend fun actualizarProducto(@Path("id") id: Int, @Body producto: ProductoRemoteDto): Response<ProductoRemoteDto>

    @PATCH("productos/{id}/stock")
    suspend fun actualizarStockProducto(@Path("id") id: Int, @Body body: StockPatchDto): Response<ProductoRemoteDto>

    @DELETE("productos/{id}")
    suspend fun eliminarProducto(@Path("id") id: Int): Response<Unit>

    // Microservicio Movimientos (CRUD completo)
    @GET("movimientos")
    suspend fun listarMovimientos(): Response<List<MovimientoRemoteDto>>

    @GET("movimientos/auditoria/{tiendaId}")
    suspend fun obtenerAuditoria(@Path("tiendaId") tiendaId: Int): Response<List<MovimientoRemoteDto>>

    @POST("movimientos/registrar")
    suspend fun registrarMovimiento(@Body movimiento: MovimientoRemoteDto): Response<MovimientoRemoteDto>

    @PATCH("movimientos/{id}/observaciones")
    suspend fun actualizarObservacionesMovimiento(
        @Path("id") id: Int,
        @Body body: ObservacionesPatchDto
    ): Response<MovimientoRemoteDto>

    @DELETE("movimientos/{id}")
    suspend fun eliminarMovimiento(@Path("id") id: Int): Response<Unit>

    // Microservicio Alertas (CRUD completo)
    @GET("alertas")
    suspend fun listarAlertas(@Query("soloActivas") soloActivas: Boolean = false): Response<List<AlertaRemoteDto>>

    @GET("alertas/quiebres")
    suspend fun listarAlertasQuiebre(): Response<List<AlertaRemoteDto>>

    @POST("alertas")
    suspend fun crearAlerta(@Body alerta: AlertaRemoteDto): Response<AlertaRemoteDto>

    @PUT("alertas/{id}")
    suspend fun actualizarAlerta(@Path("id") id: Int, @Body alerta: AlertaRemoteDto): Response<AlertaRemoteDto>

    @PATCH("alertas/{id}/resolver")
    suspend fun cambiarEstadoAlerta(
        @Path("id") id: Int,
        @Body body: AlertaResolverDto
    ): Response<AlertaRemoteDto>

    @DELETE("alertas/{id}")
    suspend fun eliminarAlerta(@Path("id") id: Int): Response<Unit>
}
