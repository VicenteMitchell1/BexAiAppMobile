package com.bexai.inventario

import android.app.Application
import com.bexai.inventario.data.local.entity.UsuarioEntity
import com.bexai.inventario.data.model.RolUsuario
import com.bexai.inventario.data.model.SesionUsuario
import com.bexai.inventario.data.remote.ModoConexion
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.remote.ServerConfigState
import com.bexai.inventario.data.remote.dto.GatewayHealthDto
import com.bexai.inventario.data.repository.IAuthRepository
import com.bexai.inventario.navigation.Destinos
import com.bexai.inventario.viewmodel.AuthViewModel
import com.bexai.inventario.viewmodel.ServerConfigViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AuthAndServerViewModelTests {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val app: Application = mockk(relaxed = true)

    @Test
    fun authViewModelLoginFlowSuccessAndErrors() {
        val repo = mockk<IAuthRepository>(relaxed = true)
        val vm = AuthViewModel(app, repo)

        // Validation error without role
        var navigatedTo: String? = null
        vm.iniciarSesion { navigatedTo = it }
        assertNull(navigatedTo)
        assertNotNull(vm.uiState.value.errorRol)

        // Select role pre-fills prefix
        vm.onRolSeleccionado(RolUsuario.GERENTE.clave)
        assertEquals("GER-", vm.uiState.value.operadorId)
        vm.onOperadorIdChange("GER-01")
        vm.onPinChange("1234")

        val usuario = UsuarioEntity(1, "GER-01", "Roberto", "ger@bexai.cl", "GERENTE", "1234", 1)
        coEvery { repo.autenticar(RolUsuario.GERENTE, "GER-01", "1234") } returns OperacionResultado.Exito(usuario, "OK")

        vm.iniciarSesion { navigatedTo = it }
        assertEquals(Destinos.PanelGerencial.ruta, navigatedTo)
        assertEquals("GER-01", SesionUsuario.operadorId)

        // Auth error from repository
        coEvery { repo.autenticar(RolUsuario.GERENTE, "GER-01", "9999") } returns OperacionResultado.Error("PIN incorrecto")
        vm.onPinChange("9999")
        navigatedTo = null
        vm.iniciarSesion { navigatedTo = it }
        assertNull(navigatedTo)
        assertEquals("PIN incorrecto", vm.uiState.value.errorGeneral)

        // Post login destinations & store selection
        vm.onTiendaSeleccionada(2, "Providencia")
        assertEquals(2, vm.uiState.value.tiendaSeleccionadaId)
        vm.onRolSeleccionado(RolUsuario.VENTAS.clave)
        assertEquals(Destinos.PanelVentas.ruta, vm.destinoPostLogin())
        vm.onRolSeleccionado(RolUsuario.OPERADOR.clave)
        assertEquals(Destinos.SelectorTienda.ruta, vm.destinoPostLogin())
    }

    @Test
    fun authViewModelRegisterRecoverAndProfileFlows() {
        val repo = mockk<IAuthRepository>(relaxed = true)
        val vm = AuthViewModel(app, repo)

        // Registro inválido
        vm.onRegistroRolChange("OPERADOR")
        vm.onRegistroOperadorIdChange("OP-05")
        vm.onRegistroNombreChange("Ju")
        vm.onRegistroCorreoChange("malo")
        vm.onRegistroPinChange("12")
        vm.onRegistroConfirmarPinChange("99")
        vm.registrarUsuario()
        assertNotNull(vm.registroState.value.errorNombre)
        assertNotNull(vm.registroState.value.errorCorreo)
        assertNotNull(vm.registroState.value.errorPin)

        // Registro válido
        val creado = UsuarioEntity(5, "OP-05", "Juan Perez", "juan@bexai.cl", "OPERADOR", "1234", 1)
        coEvery {
            repo.registrarUsuario("OP-05", "Juan Perez", "juan@bexai.cl", RolUsuario.OPERADOR, "1234", 1)
        } returns OperacionResultado.Exito(creado, "Registrado")

        vm.onRegistroNombreChange("Juan Perez")
        vm.onRegistroCorreoChange("juan@bexai.cl")
        vm.onRegistroPinChange("1234")
        vm.onRegistroConfirmarPinChange("1234")
        vm.onRegistroTiendaChange(1)
        vm.registrarUsuario()
        assertEquals("Registrado", vm.registroState.value.mensajeExito)
        vm.limpiarMensajesRegistro()
        assertNull(vm.registroState.value.mensajeExito)

        // Recuperación de PIN
        coEvery { repo.recuperarPin("BOD-01", "bod01@bexai.cl", "4321") } returns OperacionResultado.Exito(creado, "PIN cambiado")
        vm.onRecuperarIdChange("BOD-01")
        vm.onRecuperarCorreoChange("bod01@bexai.cl")
        vm.onRecuperarNuevoPinChange("4321")
        vm.onRecuperarConfirmarPinChange("4321")
        vm.recuperarPin()
        assertEquals("PIN cambiado", vm.recuperacionState.value.mensajeExito)
        vm.limpiarMensajesRecuperacion()
        assertNull(vm.recuperacionState.value.mensajeExito)

        // Edición de perfil
        SesionUsuario.iniciarSesion("BOD-01", RolUsuario.BODEGA, "Ana", "bod01@bexai.cl", 1)
        val bodUser = UsuarioEntity(2, "BOD-01", "Ana Rojas", "bod01@bexai.cl", "BODEGA", "1234", 1)
        coEvery { repo.obtenerUsuarioPorId("BOD-01") } returns bodUser
        coEvery { repo.actualizarPerfil("BOD-01", "Ana Mod", "ana@bexai.cl", 2, "5678") } returns
            OperacionResultado.Exito(bodUser.copy(nombreCompleto = "Ana Mod", correo = "ana@bexai.cl", tiendaAsignadaId = 2), "Perfil OK")

        vm.cargarPerfilActual()
        assertEquals("Ana Rojas", vm.perfilState.value.nombreCompleto)
        vm.onPerfilNombreChange("Ana Mod")
        vm.onPerfilCorreoChange("ana@bexai.cl")
        vm.onPerfilTiendaChange(2)
        vm.onPerfilNuevoPinChange("5678")
        vm.onPerfilConfirmarPinChange("5678")
        vm.guardarPerfil("Providencia")
        assertEquals("Perfil OK", vm.perfilState.value.mensajeExito)
        assertEquals("Ana Mod", SesionUsuario.nombreCompleto)
        coVerify { repo.actualizarPerfil("BOD-01", "Ana Mod", "ana@bexai.cl", 2, "5678") }
    }

    @Test
    fun serverConfigViewModelTestsHealthAndSave() {
        val cfgFlow = MutableStateFlow(ServerConfigState())
        var savedModo: ModoConexion? = null
        var cleared = false
        var synced = false

        val vm = ServerConfigViewModel(
            configActiva = cfgFlow,
            saludActualProvider = { null },
            healthTester = { url ->
                if (url.contains("error")) OperacionResultado.Error("Timeout")
                else OperacionResultado.Exito(GatewayHealthDto(status = "UP"), "OK")
            },
            syncNow = { synced = true; true },
            clearRemote = { cleared = true },
            updateConfig = { m, u, s ->
                savedModo = m
                cfgFlow.value = ServerConfigState(modo = m, baseUrl = u, syncTiempoReal = s)
            }
        )

        vm.sincronizarDesdeConfigActual()
        vm.onModoSeleccionado(ModoConexion.RED_LOCAL_WIFI)
        vm.onUrlChange("http://192.168.1.50:8080/api/")
        vm.onSyncTiempoRealChange(false)
        vm.probarConexion()
        assertTrue(vm.uiState.value.resultadoPrueba!!.contains("UP"))

        vm.onUrlChange("http://error-host:8080/api/")
        vm.probarConexion()
        assertTrue(vm.uiState.value.resultadoPrueba!!.contains("Timeout"))

        vm.onModoSeleccionado(ModoConexion.NUBE_CLOUD)
        vm.onUrlChange("http://no-https")
        vm.probarConexion()
        assertNotNull(vm.uiState.value.errorUrl)

        vm.onUrlChange("https://bexai.onrender.com/api/")
        var doneCalled = false
        vm.guardarYConectar { doneCalled = true }
        assertTrue(doneCalled)
        assertTrue(synced)
        assertEquals(ModoConexion.NUBE_CLOUD, savedModo)

        vm.onModoSeleccionado(ModoConexion.SOLO_LOCAL_OFFLINE)
        vm.probarConexion()
        assertTrue(vm.uiState.value.resultadoPrueba!!.contains("Offline"))
        vm.guardarYConectar {}
        assertTrue(cleared)
    }
}
