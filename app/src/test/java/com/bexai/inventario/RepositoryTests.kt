package com.bexai.inventario

import com.bexai.inventario.data.local.dao.AlertaDao
import com.bexai.inventario.data.local.dao.MovimientoDao
import com.bexai.inventario.data.local.dao.ProductoDao
import com.bexai.inventario.data.local.dao.TiendaDao
import com.bexai.inventario.data.local.dao.UsuarioDao
import com.bexai.inventario.data.local.entity.AlertaEntity
import com.bexai.inventario.data.local.entity.MovimientoEntity
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.local.entity.TiendaEntity
import com.bexai.inventario.data.local.entity.UsuarioEntity
import com.bexai.inventario.data.model.RolUsuario
import com.bexai.inventario.data.remote.BexAiApiService
import com.bexai.inventario.data.remote.ModoConexion
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.remote.ServerConfigState
import com.bexai.inventario.data.remote.dto.AlertaRemoteDto
import com.bexai.inventario.data.remote.dto.MovimientoRemoteDto
import com.bexai.inventario.data.remote.dto.ProductoRemoteDto
import com.bexai.inventario.data.remote.external.IndicadorItemDto
import com.bexai.inventario.data.remote.external.IndicadoresApiService
import com.bexai.inventario.data.remote.external.MindicadorResponseDto
import com.bexai.inventario.data.repository.AlertasRepository
import com.bexai.inventario.data.repository.AuthRepository
import com.bexai.inventario.data.repository.IndicadoresRepository
import com.bexai.inventario.data.repository.InventarioRepository
import com.bexai.inventario.data.repository.MovimientosRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class RepositoryTests {

    private val sampleProducto = ProductoEntity(
        id = 1,
        codigoBarras = "7801234567890",
        codigoInterno = "ELEC-001",
        nombre = "Parlante",
        categoria = "Electrónica",
        descripcion = "20W",
        precio = 29990.0,
        stockActual = 10,
        stockMinimo = 5,
        tiendaId = 1
    )

    // ---------- AuthRepository ----------

    @Test
    fun authRepositoryHandlesLoginRegisterRecoveryAndProfile() = runTest {
        val dao = mockk<UsuarioDao>(relaxed = true)
        val repo = AuthRepository(dao)

        val bod01 = UsuarioEntity(1, "BOD-01", "Ana", "bod01@bexai.cl", "BODEGA", "1234", 1)
        coEvery { dao.contar() } returns 0 andThen 4
        coEvery { dao.obtenerPorOperadorId("BOD-01") } returns bod01
        coEvery { dao.obtenerPorOperadorId("OP-99") } returns null
        coEvery { dao.obtenerPorCorreo("nuevo@bexai.cl") } returns null
        coEvery { dao.insertar(any()) } returns 5L

        // Login ok
        val loginOk = repo.autenticar(RolUsuario.BODEGA, "bod-01", "1234")
        assertTrue(loginOk is OperacionResultado.Exito)

        // Wrong role
        val wrongRole = repo.autenticar(RolUsuario.GERENTE, "BOD-01", "1234")
        assertTrue(wrongRole is OperacionResultado.Error)

        // Wrong PIN
        val wrongPin = repo.autenticar(RolUsuario.BODEGA, "BOD-01", "9999")
        assertTrue(wrongPin is OperacionResultado.Error)

        // Demo fallback
        val demo = repo.autenticar(RolUsuario.OPERADOR, "OP-99", "")
        assertTrue(demo is OperacionResultado.Exito)

        // Register new user
        val regOk = repo.registrarUsuario("OP-99", "Nuevo", "nuevo@bexai.cl", RolUsuario.OPERADOR, "1234", 1)
        assertTrue(regOk is OperacionResultado.Exito)
        coVerify { dao.insertar(any()) }

        // Register duplicate ID
        val regDup = repo.registrarUsuario("BOD-01", "Dup", "otro@bexai.cl", RolUsuario.BODEGA, "1234", 1)
        assertTrue(regDup is OperacionResultado.Error)

        // Recover PIN
        val recMismatch = repo.recuperarPin("BOD-01", "wrong@bexai.cl", "5678")
        assertTrue(recMismatch is OperacionResultado.Error)
        val recOk = repo.recuperarPin("BOD-01", "bod01@bexai.cl", "5678")
        assertTrue(recOk is OperacionResultado.Exito)
        coVerify { dao.actualizar(match { it.pin == "5678" }) }

        // Update profile
        val profOk = repo.actualizarPerfil("BOD-01", "Ana Mod", "nuevo@bexai.cl", 2, "9999")
        assertTrue(profOk is OperacionResultado.Exito)

        // Get user
        assertNotNull(repo.obtenerUsuarioPorId("BOD-01"))
    }

    // ---------- InventarioRepository ----------

    @Test
    fun inventarioRepositoryWorksOfflineAndRemote() = runTest {
        val prodDao = mockk<ProductoDao>(relaxed = true)
        val tiendaDao = mockk<TiendaDao>(relaxed = true)
        val api = mockk<BexAiApiService>()
        val cfgFlow = MutableStateFlow(ServerConfigState(modo = ModoConexion.SOLO_LOCAL_OFFLINE))
        val tiendasRem = MutableStateFlow<List<TiendaEntity>>(emptyList())
        val prodRem = MutableStateFlow<List<ProductoEntity>>(emptyList())

        every { tiendaDao.listarActivas() } returns flowOf(listOf(TiendaEntity(1, "Central", "TIENDA", "Dir", -33.4, -70.6)))
        every { prodDao.listarTodos() } returns flowOf(listOf(sampleProducto, sampleProducto.copy(id = 2, stockActual = 2)))
        coEvery { prodDao.obtenerPorId(1) } returns sampleProducto
        coEvery { prodDao.buscarPorCodigo("7801234567890") } returns listOf(sampleProducto)
        coEvery { prodDao.buscarPorCodigoYTienda("7801234567890", 1) } returns sampleProducto

        val repo = InventarioRepository(
            productoDao = prodDao,
            tiendaDao = tiendaDao,
            apiProvider = { api },
            syncCoordinator = { true },
            serverStateFlow = cfgFlow,
            tiendasRemotasFlow = tiendasRem,
            productosRemotosFlow = prodRem
        )

        // Offline queries & CRUD
        assertEquals(1, repo.listarTiendasLocales().first().size)
        assertEquals(2, repo.listarProductosPorTienda(1).first().size)
        assertEquals(1, repo.productosConQuiebre().first().size)
        assertNotNull(repo.obtenerProductoPorId(1))
        assertEquals(1, repo.buscarPorCodigo("7801234567890").size)
        assertNotNull(repo.buscarPorCodigoYTienda("7801234567890", 1))
        assertTrue(repo.crearProducto(sampleProducto) is OperacionResultado.Exito)
        assertTrue(repo.actualizarProducto(sampleProducto) is OperacionResultado.Exito)
        assertTrue(repo.eliminarProducto(sampleProducto) is OperacionResultado.Exito)

        // Switch to remote mode
        cfgFlow.value = ServerConfigState(modo = ModoConexion.EMULADOR_LOCAL)
        val dto = ProductoRemoteDto.fromEntity(sampleProducto)
        coEvery { api.crearProducto(any()) } returns Response.success(dto)
        coEvery { api.actualizarProducto(1, any()) } returns Response.success(dto)
        coEvery { api.eliminarProducto(1) } returns Response.success(Unit)
        coEvery { api.buscarProductoPorCodigo("7801234567890", 1) } returns Response.success(dto)

        assertTrue(repo.crearProducto(sampleProducto) is OperacionResultado.Exito)
        assertTrue(repo.actualizarProducto(sampleProducto) is OperacionResultado.Exito)
        assertTrue(repo.eliminarProducto(sampleProducto) is OperacionResultado.Exito)
        assertNotNull(repo.buscarPorCodigoYTienda("7801234567890", 1))
        assertTrue(repo.sincronizarTiendas())
        assertTrue(repo.sincronizarProductos(1))

        // Remote error handling
        coEvery { api.crearProducto(any()) } returns Response.error(
            400,
            ResponseBody.create(
                MediaType.parse("application/json"),
                """{"message":"Código duplicado"}"""
            )
        )
        val err = repo.crearProducto(sampleProducto)
        assertTrue(err is OperacionResultado.Error)
        assertEquals("Código duplicado", (err as OperacionResultado.Error).mensaje)
    }

    // ---------- MovimientosRepository ----------

    @Test
    fun movimientosRepositoryValidatesAndExecutesLocalAndRemote() = runTest {
        val movDao = mockk<MovimientoDao>(relaxed = true)
        val prodDao = mockk<ProductoDao>(relaxed = true)
        val alertaDao = mockk<AlertaDao>(relaxed = true)
        val api = mockk<BexAiApiService>()
        val cfgFlow = MutableStateFlow(ServerConfigState(modo = ModoConexion.SOLO_LOCAL_OFFLINE))
        val movRem = MutableStateFlow<List<MovimientoEntity>>(emptyList())

        every { movDao.listarRecientes() } returns flowOf(emptyList())
        coEvery { alertaDao.buscarActivaPorProducto(1) } returns null
        coEvery { movDao.obtenerPorId(1) } returns MovimientoEntity(1, 1, 1, "ENTRADA", 5, "2026-01-01", "OP-01")

        val repo = MovimientosRepository(
            movimientoDao = movDao,
            productoDao = prodDao,
            alertaDao = alertaDao,
            apiProvider = { api },
            syncCoordinator = { true },
            serverStateFlow = cfgFlow,
            movimientosRemotosFlow = movRem
        )

        // Invalid type & insufficient stock
        assertTrue(repo.registrarMovimiento(sampleProducto, "OTRO", 1, "OP-01") is OperacionResultado.Error)
        assertTrue(repo.registrarMovimiento(sampleProducto, "SALIDA", 50, "OP-01") is OperacionResultado.Error)

        // Salida triggering low-stock alert locally
        val salidaOk = repo.registrarMovimiento(sampleProducto, "SALIDA", 7, "OP-01", "Venta")
        assertTrue(salidaOk is OperacionResultado.Exito)
        coVerify { prodDao.actualizarProducto(match { it.stockActual == 3 }) }
        coVerify { alertaDao.insertarAlerta(any()) }

        // Update obs & delete local
        assertTrue(repo.actualizarObservaciones(1, "Actualizada") is OperacionResultado.Exito)
        assertTrue(repo.eliminarMovimiento(MovimientoEntity(1, 1, 1, "ENTRADA", 5, "2026-01-01", "OP-01")) is OperacionResultado.Exito)

        // Remote mode
        cfgFlow.value = ServerConfigState(modo = ModoConexion.EMULADOR_LOCAL)
        val movDto = MovimientoRemoteDto(1, 1, 1, "ENTRADA", 5, "2026-01-01", "OP-01", "OK")
        coEvery { api.registrarMovimiento(any()) } returns Response.success(movDto)
        coEvery { api.actualizarObservacionesMovimiento(1, any()) } returns Response.success(movDto)
        coEvery { api.eliminarMovimiento(1) } returns Response.success(Unit)

        assertTrue(repo.registrarMovimiento(sampleProducto, "ENTRADA", 5, "OP-01") is OperacionResultado.Exito)
        assertTrue(repo.actualizarObservaciones(1, "Remota") is OperacionResultado.Exito)
        assertTrue(repo.eliminarMovimiento(movDto.toEntity()) is OperacionResultado.Exito)
    }

    // ---------- AlertasRepository ----------

    @Test
    fun alertasRepositoryWorksOfflineAndRemote() = runTest {
        val alertaDao = mockk<AlertaDao>(relaxed = true)
        val api = mockk<BexAiApiService>()
        val cfgFlow = MutableStateFlow(ServerConfigState(modo = ModoConexion.SOLO_LOCAL_OFFLINE))
        val alertasRem = MutableStateFlow<List<AlertaEntity>>(emptyList())

        val alerta = AlertaEntity(1, 1, "Parlante", 1, 2, 5, "2026-01-01", false)
        every { alertaDao.listarTodas() } returns flowOf(listOf(alerta))

        val repo = AlertasRepository(
            alertaDao = alertaDao,
            apiProvider = { api },
            syncCoordinator = { true },
            serverStateFlow = cfgFlow,
            alertasRemotasFlow = alertasRem
        )

        assertEquals(1, repo.listarAlertas().first().size)
        assertTrue(repo.crearAlerta(alerta) is OperacionResultado.Exito)
        assertTrue(repo.cambiarEstadoResuelta(alerta, true) is OperacionResultado.Exito)
        assertTrue(repo.eliminarAlerta(alerta) is OperacionResultado.Exito)

        // Remote
        cfgFlow.value = ServerConfigState(modo = ModoConexion.EMULADOR_LOCAL)
        val dto = AlertaRemoteDto.fromEntity(alerta)
        coEvery { api.crearAlerta(any()) } returns Response.success(dto)
        coEvery { api.cambiarEstadoAlerta(1, any()) } returns Response.success(dto.copy(resuelta = true))
        coEvery { api.eliminarAlerta(1) } returns Response.success(Unit)

        assertTrue(repo.crearAlerta(alerta) is OperacionResultado.Exito)
        assertTrue(repo.cambiarEstadoResuelta(alerta, true) is OperacionResultado.Exito)
        assertTrue(repo.eliminarAlerta(alerta) is OperacionResultado.Exito)
    }

    // ---------- IndicadoresRepository ----------

    @Test
    fun indicadoresRepositoryFetchesAndHandlesErrors() = runTest {
        val api = mockk<IndicadoresApiService>()
        val repo = IndicadoresRepository { api }

        coEvery { api.obtenerIndicadores() } returns Response.success(
            MindicadorResponseDto(
                fecha = "2026-12-05T00:00:00Z",
                autor = "mindicador.cl",
                uf = IndicadorItemDto(valor = 38500.0),
                dolar = IndicadorItemDto(valor = 950.0),
                euro = IndicadorItemDto(valor = 1020.0)
            )
        )
        val ok = repo.obtenerIndicadoresDelDia()
        assertTrue(ok is OperacionResultado.Exito)
        assertEquals(950.0, (ok as OperacionResultado.Exito).datos.dolarObservado, 0.01)

        coEvery { api.obtenerIndicadores() } returns Response.success(MindicadorResponseDto())
        assertTrue(repo.obtenerIndicadoresDelDia() is OperacionResultado.Error)

        coEvery { api.obtenerIndicadores() } throws RuntimeException("Sin red")
        assertTrue(repo.obtenerIndicadoresDelDia() is OperacionResultado.Error)
    }
}
