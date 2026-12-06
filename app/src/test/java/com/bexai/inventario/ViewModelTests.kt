package com.bexai.inventario

import android.app.Application
import com.bexai.inventario.data.local.IReporteExporter
import com.bexai.inventario.data.local.entity.AlertaEntity
import com.bexai.inventario.data.local.entity.MovimientoEntity
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.local.entity.TiendaEntity
import com.bexai.inventario.data.model.IndicadoresEconomicos
import com.bexai.inventario.data.model.RolUsuario
import com.bexai.inventario.data.remote.ModoConexion
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.remote.ServerConfigState
import com.bexai.inventario.data.repository.IAlertasRepository
import com.bexai.inventario.data.repository.IIndicadoresRepository
import com.bexai.inventario.data.repository.IInventarioRepository
import com.bexai.inventario.data.repository.IMovimientosRepository
import com.bexai.inventario.viewmodel.AlertasViewModel
import com.bexai.inventario.viewmodel.GerencialViewModel
import com.bexai.inventario.viewmodel.InventarioViewModel
import com.bexai.inventario.viewmodel.MovimientoViewModel
import com.bexai.inventario.viewmodel.ScannerViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ViewModelTests {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val app: Application = mockk(relaxed = true)

    private val sampleTienda = TiendaEntity(1, "Central", "TIENDA", "Alameda 100", -33.45, -70.67)
    private val sampleProducto = ProductoEntity(
        id = 1,
        codigoBarras = "7801234567890",
        codigoInterno = "ELEC-001",
        nombre = "Parlante Bluetooth Pro",
        categoria = "Electrónica",
        descripcion = "20W",
        precio = 29990.0,
        stockActual = 15,
        stockMinimo = 5,
        tiendaId = 1
    )

    private fun mockInventarioRepo(): IInventarioRepository {
        val repo = mockk<IInventarioRepository>(relaxed = true)
        every { repo.listarTiendas() } returns flowOf(listOf(sampleTienda))
        every { repo.listarTodosLosProductos() } returns flowOf(listOf(sampleProducto))
        every { repo.productosConQuiebre() } returns flowOf(listOf(sampleProducto.copy(stockActual = 2)))
        coEvery { repo.obtenerProductoPorId(1) } returns sampleProducto
        return repo
    }

    @Test
    fun inventarioViewModelCrudAndSyncWork() {
        val repo = mockInventarioRepo()
        val cfgFlow = MutableStateFlow(ServerConfigState(modo = ModoConexion.EMULADOR_LOCAL))
        val vm = InventarioViewModel(
            application = app,
            repository = repo,
            serverConfig = cfgFlow,
            syncCoordinator = { true },
            autoSyncOnInit = false
        )

        vm.setTiendaActiva(1, "Central")
        vm.onBusquedaChange("Parlante")
        assertEquals(1, vm.uiState.value.tiendaActivaId)

        // Sync success & offline
        vm.sincronizarProductos(1)
        assertNotNull(vm.uiState.value.mensajeExito)
        vm.limpiarMensajes()
        cfgFlow.value = ServerConfigState(modo = ModoConexion.SOLO_LOCAL_OFFLINE)
        vm.sincronizarTiendas()
        assertTrue(vm.uiState.value.mensajeExito!!.contains("offline"))

        // Form validation errors
        vm.abrirDialogoCrearProducto()
        vm.guardarProducto()
        assertNotNull(vm.uiState.value.formProducto.errorNombre)

        // Create product
        coEvery { repo.crearProducto(any()) } returns OperacionResultado.Exito(sampleProducto, "Creado OK")
        vm.onFormCodigoBarrasChange("7801234567899")
        vm.onFormCodigoInternoChange("ELEC-99")
        vm.onFormNombreChange("Mouse Gamer")
        vm.onFormCategoriaChange("Electrónica")
        vm.onFormDescripcionChange("RGB")
        vm.onFormPrecioChange("19990")
        vm.onFormStockActualChange("10")
        vm.onFormStockMinimoChange("3")
        vm.onFormTiendaIdChange(1)
        vm.guardarProducto()
        assertEquals("Creado OK", vm.uiState.value.mensajeExito)
        assertFalse(vm.uiState.value.formProducto.visible)

        // Edit & delete product
        coEvery { repo.actualizarProducto(any()) } returns OperacionResultado.Exito(sampleProducto, "Editado OK")
        vm.abrirDialogoEditarProducto(sampleProducto)
        vm.guardarProducto()
        assertEquals("Editado OK", vm.uiState.value.mensajeExito)

        coEvery { repo.eliminarProducto(sampleProducto) } returns OperacionResultado.Exito(Unit, "Eliminado OK")
        vm.solicitarEliminarProducto(sampleProducto)
        vm.confirmarEliminarProducto()
        assertEquals("Eliminado OK", vm.uiState.value.mensajeExito)

        // Seed data
        vm.cargarDatosDePrueba()
        coVerify { repo.cargarDatosDePrueba(any(), any()) }
    }

    @Test
    fun movimientoViewModelRegistersEditsAndDeletes() {
        val invRepo = mockInventarioRepo()
        val movRepo = mockk<IMovimientosRepository>(relaxed = true)
        val mov = MovimientoEntity(1, 1, 1, "ENTRADA", 5, "2026-12-05T00:00:00Z", "BOD-01", "OK")
        every { movRepo.listarRecientes() } returns flowOf(listOf(mov))
        every { movRepo.listarPorTienda(1) } returns flowOf(listOf(mov))

        val vm = MovimientoViewModel(app, invRepo, movRepo)
        vm.cargarProducto(1)
        assertEquals(sampleProducto, vm.uiState.value.productoActual)

        // RBAC restriction alert for OPERADOR
        vm.onTipoMovimientoChange("AJUSTE", RolUsuario.OPERADOR)
        assertTrue(vm.uiState.value.mostrarAlertaSinPermisoAjuste)

        // Register valid ENTRADA
        coEvery {
            movRepo.registrarMovimiento(sampleProducto, "ENTRADA", 5, "BOD-01", "Reposición")
        } returns OperacionResultado.Exito(mov, "Movimiento registrado")

        vm.onTipoMovimientoChange("ENTRADA", RolUsuario.BODEGA)
        vm.onCantidadChange("5")
        vm.onObservacionesChange("Reposición")
        vm.registrarMovimiento("BOD-01", RolUsuario.BODEGA)
        assertTrue(vm.uiState.value.mensajeExito!!.contains("Movimiento registrado"))
        vm.limpiarMensajes()

        // Edit observations
        coEvery { movRepo.actualizarObservaciones(1, "Corregido") } returns
            OperacionResultado.Exito(mov.copy(observaciones = "Corregido"), "Observación OK")
        vm.abrirEditarObservaciones(mov)
        vm.onEditObservacionesChange("Corregido")
        vm.guardarObservacionesEditadas()
        assertEquals("Observación OK", vm.uiState.value.mensajeExito)

        // Delete movement
        coEvery { movRepo.eliminarMovimiento(mov) } returns OperacionResultado.Exito(Unit, "Borrado OK")
        vm.solicitarEliminarMovimiento(mov)
        vm.confirmarEliminarMovimiento()
        assertEquals("Borrado OK", vm.uiState.value.mensajeExito)
    }

    @Test
    fun alertasViewModelCrudAndFiltersWork() {
        val invRepo = mockInventarioRepo()
        val alertasRepo = mockk<IAlertasRepository>(relaxed = true)
        val alerta = AlertaEntity(1, 1, "Parlante", 1, 2, 5, "2026-12-05", false)
        every { alertasRepo.listarAlertas() } returns flowOf(listOf(alerta))

        val cfgFlow = MutableStateFlow(ServerConfigState(modo = ModoConexion.EMULADOR_LOCAL))
        val vm = AlertasViewModel(app, alertasRepo, invRepo, cfgFlow) { true }

        vm.toggleSoloActivas(false)
        assertFalse(vm.uiState.value.soloActivas)

        vm.refrescarAlertas()
        assertNull(vm.uiState.value.mensajeError)

        // Create alert validation + success
        vm.abrirDialogoCrearAlerta()
        vm.crearAlerta()
        assertNotNull(vm.uiState.value.formAlerta.errorProductoId)

        coEvery { alertasRepo.crearAlerta(any()) } returns OperacionResultado.Exito(alerta, "Alerta creada")
        vm.onProductoIdChange("1")
        vm.onNombreProductoChange("Parlante")
        vm.onTiendaIdChange("1")
        vm.onStockActualChange("2")
        vm.onStockMinimoChange("5")
        vm.crearAlerta()
        assertEquals("Alerta creada", vm.uiState.value.mensajeExito)

        // Resolve & delete
        coEvery { alertasRepo.cambiarEstadoResuelta(alerta, true) } returns
            OperacionResultado.Exito(alerta.copy(resuelta = true), "Resuelta")
        vm.cambiarEstadoResuelta(alerta, true)
        assertEquals("Resuelta", vm.uiState.value.mensajeExito)

        coEvery { alertasRepo.eliminarAlerta(alerta) } returns OperacionResultado.Exito(Unit, "Eliminada")
        vm.eliminarAlerta(alerta)
        assertEquals("Eliminada", vm.uiState.value.mensajeExito)
    }

    @Test
    fun gerencialViewModelLoadsExternalApiAndExportsCsv() {
        val invRepo = mockInventarioRepo()
        val movRepo = mockk<IMovimientosRepository>(relaxed = true)
        every { movRepo.listarRecientes() } returns flowOf(emptyList())

        val indRepo = mockk<IIndicadoresRepository>()
        val indicadores = IndicadoresEconomicos(950.0, 38500.0, 1020.0, "2026-12-05")
        coEvery { indRepo.obtenerIndicadoresDelDia() } returns OperacionResultado.Exito(indicadores, "OK")

        val exporter = mockk<IReporteExporter>()
        coEvery { exporter.exportarCsv(any(), any()) } returns Result.success("Downloads/BexAI_Inventario.csv")

        val cfgFlow = MutableStateFlow(ServerConfigState(modo = ModoConexion.EMULADOR_LOCAL))
        val vm = GerencialViewModel(
            application = app,
            invRepo = invRepo,
            movRepo = movRepo,
            indicadoresRepo = indRepo,
            reporteExporter = exporter,
            serverConfig = cfgFlow,
            syncCoordinator = { true },
            cargarIndicadoresAlInicio = true
        )

        assertEquals(indicadores, vm.uiState.value.indicadoresExternos)

        // Export CSV
        vm.exportarReporteCSV(listOf(sampleProducto))
        assertEquals("Downloads/BexAI_Inventario.csv", vm.uiState.value.rutaArchivoExportado)
        assertTrue(vm.construirContenidoCsv(listOf(sampleProducto)).contains("Parlante Bluetooth Pro"))

        // Error case
        coEvery { exporter.exportarCsv(any(), any()) } returns Result.failure(RuntimeException("Sin permisos"))
        vm.exportarReporteCSV(listOf(sampleProducto))
        assertTrue(vm.uiState.value.mensajeError!!.contains("Sin permisos"))

        vm.refrescarAhora()
        assertEquals("Datos gerenciales actualizados", vm.uiState.value.mensajeExito)
    }

    @Test
    fun scannerViewModelFindsAndHandlesNotFound() {
        val invRepo = mockInventarioRepo()
        coEvery { invRepo.buscarPorCodigoYTienda("7801234567890", 1) } returns sampleProducto
        coEvery { invRepo.buscarPorCodigo("7801234567890") } returns listOf(sampleProducto)
        coEvery { invRepo.buscarPorCodigo("0000") } returns emptyList()

        val vm = ScannerViewModel(app, invRepo)
        vm.setTiendaActiva(1)

        // Blank error
        vm.buscarProducto()
        assertNotNull(vm.uiState.value.mensajeError)

        // Sample selection
        vm.seleccionarCodigoPrueba("7801234567890")
        assertEquals(sampleProducto, vm.uiState.value.productoEncontrado)
        assertNull(vm.uiState.value.mensajeError)

        // Not found
        vm.onCodigoChange("0000")
        vm.buscarProducto()
        assertNotNull(vm.uiState.value.mensajeError)

        vm.limpiarResultados()
        assertNull(vm.uiState.value.productoEncontrado)
    }
}
