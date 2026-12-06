package com.bexai.inventario

import android.content.Context
import android.content.SharedPreferences
import com.bexai.inventario.data.remote.BackendRealtimeHub
import com.bexai.inventario.data.remote.BexAiApiService
import com.bexai.inventario.data.remote.ModoConexion
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.remote.RetrofitClient
import com.bexai.inventario.data.remote.ServerConfig
import com.bexai.inventario.data.remote.dto.AlertaRemoteDto
import com.bexai.inventario.data.remote.dto.GatewayHealthDto
import com.bexai.inventario.data.remote.dto.MovimientoRemoteDto
import com.bexai.inventario.data.remote.dto.ProductoRemoteDto
import com.bexai.inventario.data.remote.dto.TiendaRemoteDto
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType
import okhttp3.ResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class RemoteLayerTests {

    @After
    fun tearDown() {
        unmockkObject(RetrofitClient)
        BackendRealtimeHub.limpiarDatosRemotos()
    }

    @Test
    fun serverConfigUpdatesAndReportsConnection() {
        val ctx = mockk<Context>(relaxed = true)
        val sp = mockk<SharedPreferences>(relaxed = true)
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        every { ctx.applicationContext } returns ctx
        every { ctx.getSharedPreferences(any(), any()) } returns sp
        every { sp.getString("modo_conexion", any()) } returns ModoConexion.EMULADOR_LOCAL.name
        every { sp.getString("base_url", any()) } returns ServerConfig.DEFAULT_EMULATOR_URL
        every { sp.getBoolean("sync_tiempo_real", any()) } returns true
        every { sp.edit() } returns editor
        every { editor.putString(any(), any()) } returns editor
        every { editor.putBoolean(any(), any()) } returns editor

        ServerConfig.init(ctx)
        ServerConfig.actualizarConfiguracion(ModoConexion.RED_LOCAL_WIFI, "http://192.168.1.20:8080", false)
        assertEquals("http://192.168.1.20:8080/api/", ServerConfig.state.value.baseUrl)
        assertFalse(ServerConfig.state.value.syncTiempoReal)

        ServerConfig.reportarEstadoConexion(true)
        assertTrue(ServerConfig.state.value.conectadoBackend)
        assertNull(ServerConfig.state.value.ultimoErrorConexion)

        ServerConfig.reportarEstadoConexion(false, "Caído")
        assertFalse(ServerConfig.state.value.conectadoBackend)
        assertEquals("Caído", ServerConfig.state.value.ultimoErrorConexion)

        ServerConfig.actualizarConfiguracion(ModoConexion.SOLO_LOCAL_OFFLINE, "", true)
        assertFalse(ServerConfig.state.value.usaBackendRemoto)
        ServerConfig.actualizarConfiguracion(ModoConexion.EMULADOR_LOCAL, ServerConfig.DEFAULT_EMULATOR_URL, true)
    }

    @Test
    fun retrofitClientCreatesCachedServicesAndExtractsErrors() {
        val api1 = RetrofitClient.getApiForUrl("http://10.0.2.2:8080")
        val api2 = RetrofitClient.getApiForUrl("http://10.0.2.2:8080/api/")
        assertTrue(api1 === api2)

        val errJson = Response.error<String>(
            404,
            ResponseBody.create(MediaType.parse("application/json"), """{"message":"No encontrado"}""")
        )
        assertEquals("No encontrado", RetrofitClient.extraerMensajeError(errJson))

        val errEmpty = Response.error<String>(500, ResponseBody.create(MediaType.parse("text/plain"), ""))
        assertEquals("Error HTTP 500", RetrofitClient.extraerMensajeError(errEmpty))
    }

    @Test
    fun backendRealtimeHubSyncsAndTestsHealth() = runTest {
        ServerConfig.actualizarConfiguracion(ModoConexion.EMULADOR_LOCAL, ServerConfig.DEFAULT_EMULATOR_URL, true)
        val mockApi = mockk<BexAiApiService>()
        mockkObject(RetrofitClient)
        every { RetrofitClient.api } returns mockApi
        every { RetrofitClient.getApiForUrl(any()) } returns mockApi

        coEvery { mockApi.verificarSalud() } returns Response.success(GatewayHealthDto(status = "UP"))
        coEvery { mockApi.listarTiendas() } returns Response.success(listOf(TiendaRemoteDto(id = 1, nombre = "Central")))
        coEvery { mockApi.listarTodosProductos() } returns Response.success(listOf(ProductoRemoteDto(id = 1, nombre = "Prod")))
        coEvery { mockApi.listarMovimientos() } returns Response.success(listOf(MovimientoRemoteDto(id = 1)))
        coEvery { mockApi.listarAlertas(false) } returns Response.success(listOf(AlertaRemoteDto(id = 1)))

        val healthOk = BackendRealtimeHub.probarSalud(null)
        assertTrue(healthOk is OperacionResultado.Exito)
        assertNotNull(BackendRealtimeHub.saludGateway.value)

        val syncOk = BackendRealtimeHub.sincronizarAhora()
        assertTrue(syncOk)
        assertEquals(1, BackendRealtimeHub.tiendasRemotas.value.size)
        assertEquals(1, BackendRealtimeHub.productosRemotos.value.size)
        assertEquals(1, BackendRealtimeHub.movimientosRemotos.value.size)
        assertEquals(1, BackendRealtimeHub.alertasRemotas.value.size)

        // Error branches
        coEvery { mockApi.verificarSalud() } throws RuntimeException("Timeout")
        val healthErr = BackendRealtimeHub.probarSalud("http://192.168.1.99:8080/api/")
        assertTrue(healthErr is OperacionResultado.Error)

        coEvery { mockApi.listarTiendas() } throws RuntimeException("Down")
        coEvery { mockApi.listarTodosProductos() } throws RuntimeException("Down")
        coEvery { mockApi.listarMovimientos() } throws RuntimeException("Down")
        coEvery { mockApi.listarAlertas(false) } throws RuntimeException("Down")
        assertFalse(BackendRealtimeHub.sincronizarAhora())

        BackendRealtimeHub.limpiarDatosRemotos()
        assertTrue(BackendRealtimeHub.productosRemotos.value.isEmpty())
    }
}
