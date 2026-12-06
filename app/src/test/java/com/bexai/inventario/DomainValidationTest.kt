package com.bexai.inventario

import com.bexai.inventario.data.local.entity.AlertaEntity
import com.bexai.inventario.data.local.entity.MovimientoEntity
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.local.entity.TiendaEntity
import com.bexai.inventario.data.model.IndicadoresEconomicos
import com.bexai.inventario.data.model.OperadorSistema
import com.bexai.inventario.data.model.RolUsuario
import com.bexai.inventario.data.model.SesionUsuario
import com.bexai.inventario.data.model.SupervisorSistema
import com.bexai.inventario.data.remote.ModoConexion
import com.bexai.inventario.data.remote.ServerConfig
import com.bexai.inventario.data.remote.dto.AlertaRemoteDto
import com.bexai.inventario.data.remote.dto.MovimientoRemoteDto
import com.bexai.inventario.data.remote.dto.ProductoRemoteDto
import com.bexai.inventario.data.remote.dto.TiendaRemoteDto
import com.bexai.inventario.data.remote.external.IndicadorItemDto
import com.bexai.inventario.data.remote.external.MindicadorResponseDto
import com.bexai.inventario.domain.location.LocationUtils
import com.bexai.inventario.domain.validation.AlertaValidator
import com.bexai.inventario.domain.validation.AuthValidator
import com.bexai.inventario.domain.validation.MovimientoValidator
import com.bexai.inventario.domain.validation.ProductoValidator
import com.bexai.inventario.domain.validation.ServerConfigValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainValidationTest {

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

    @Test
    fun authValidatorEnforcesPrefixAndPinByRole() {
        val sinRol = AuthValidator.validarLogin("", "OP-01", "")
        assertFalse(sinRol.esValido)
        assertNotNull(sinRol.errorRol)

        val prefijoIncorrecto = AuthValidator.validarLogin("BODEGA", "OP-01", "1234")
        assertFalse(prefijoIncorrecto.esValido)
        assertNotNull(prefijoIncorrecto.errorOperadorId)

        val idCorto = AuthValidator.validarLogin("OPERADOR", "OP-1", "")
        assertFalse(idCorto.esValido)
        assertNotNull(idCorto.errorOperadorId)

        val sinPin = AuthValidator.validarLogin("GERENTE", "GER-01", "")
        assertFalse(sinPin.esValido)
        assertNotNull(sinPin.errorPin)

        val pinInvalido = AuthValidator.validarLogin("BODEGA", "BOD-01", "12a")
        assertFalse(pinInvalido.esValido)
        assertNotNull(pinInvalido.errorPin)

        val ok = AuthValidator.validarLogin("BODEGA", "bod-02", "1234")
        assertTrue(ok.esValido)
        assertEquals("BOD-02", ok.idNormalizado)
        assertEquals(RolUsuario.BODEGA, ok.rol)

        assertTrue(AuthValidator.esPinValidoInput("1234"))
        assertFalse(AuthValidator.esPinValidoInput("12345"))
        assertFalse(AuthValidator.esPinValidoInput("12a4"))
    }

    @Test
    fun authValidatorValidatesRegistrationRecoveryAndProfile() {
        val regSinRol = AuthValidator.validarRegistro("", "OP-02", "Juan", "j@bexai.cl", "1234", "1234")
        assertFalse(regSinRol.esValido)
        assertNotNull(regSinRol.errorRol)

        val regInvalido = AuthValidator.validarRegistro("OPERADOR", "BAD", "Ju", "correo-mal", "12", "99")
        assertFalse(regInvalido.esValido)
        assertNotNull(regInvalido.errorOperadorId)
        assertNotNull(regInvalido.errorNombre)
        assertNotNull(regInvalido.errorCorreo)
        assertNotNull(regInvalido.errorPin)

        val regPinDistinto = AuthValidator.validarRegistro("OPERADOR", "OP-09", "Juan Perez", "juan@bexai.cl", "1234", "4321")
        assertFalse(regPinDistinto.esValido)
        assertNotNull(regPinDistinto.errorConfirmarPin)

        val regValido = AuthValidator.validarRegistro("VENTAS", "ven-05", "Maria Lopez", "MARIA@bexai.cl", "5678", "5678")
        assertTrue(regValido.esValido)
        assertEquals("VEN-05", regValido.idNormalizado)
        assertEquals("maria@bexai.cl", regValido.correoNormalizado)

        val recInvalido = AuthValidator.validarRecuperacionPin("OP", "malo", "1234", "9999")
        assertFalse(recInvalido.esValido)
        assertNotNull(recInvalido.errorOperadorId)
        assertNotNull(recInvalido.errorCorreo)
        assertNotNull(recInvalido.errorConfirmarPin)

        val recValido = AuthValidator.validarRecuperacionPin("BOD-01", "bod01@bexai.cl", "4321", "4321")
        assertTrue(recValido.esValido)

        val perfSinCambioPin = AuthValidator.validarEdicionPerfil("Ana Rojas", "ana@bexai.cl", "", "")
        assertTrue(perfSinCambioPin.esValido)

        val perfPinMismatch = AuthValidator.validarEdicionPerfil("Ana Rojas", "ana@bexai.cl", "1234", "0000")
        assertFalse(perfPinMismatch.esValido)
        assertNotNull(perfPinMismatch.errorConfirmarPin)
    }

    @Test
    fun movimientoValidatorEnforcesRbacAndStockRules() {
        val sinProducto = MovimientoValidator.validarMovimiento(null, "ENTRADA", "5", "", RolUsuario.OPERADOR)
        assertFalse(sinProducto.esValido)
        assertNotNull(sinProducto.errorGeneral)

        val ajusteDenegado = MovimientoValidator.validarMovimiento(
            producto = sampleProducto,
            tipoMovimiento = "AJUSTE",
            cantidadTexto = "10",
            observaciones = "Ajuste de prueba válido",
            rol = RolUsuario.OPERADOR
        )
        assertFalse(ajusteDenegado.esValido)
        assertNotNull(ajusteDenegado.errorGeneral)

        val entradaCero = MovimientoValidator.validarMovimiento(sampleProducto, "ENTRADA", "0", "", RolUsuario.OPERADOR)
        assertFalse(entradaCero.esValido)
        assertNotNull(entradaCero.errorCantidad)

        val limiteExcedido = MovimientoValidator.validarMovimiento(sampleProducto, "ENTRADA", "5001", "", RolUsuario.OPERADOR)
        assertFalse(limiteExcedido.esValido)
        assertNotNull(limiteExcedido.errorCantidad)

        val salidaExcesiva = MovimientoValidator.validarMovimiento(
            producto = sampleProducto,
            tipoMovimiento = "SALIDA",
            cantidadTexto = "25",
            observaciones = "",
            rol = RolUsuario.OPERADOR
        )
        assertFalse(salidaExcesiva.esValido)
        assertNotNull(salidaExcesiva.errorCantidad)

        val ajusteSinMotivo = MovimientoValidator.validarMovimiento(
            producto = sampleProducto,
            tipoMovimiento = "AJUSTE",
            cantidadTexto = "0",
            observaciones = "Corto",
            rol = RolUsuario.BODEGA
        )
        assertFalse(ajusteSinMotivo.esValido)
        assertNotNull(ajusteSinMotivo.errorObservaciones)

        val ajusteValido = MovimientoValidator.validarMovimiento(
            producto = sampleProducto,
            tipoMovimiento = "AJUSTE",
            cantidadTexto = "0",
            observaciones = "Merma por rotura en góndola",
            rol = RolUsuario.GERENTE
        )
        assertTrue(ajusteValido.esValido)
        assertEquals(0, ajusteValido.cantidadNumerica)

        val diagInvalido = MovimientoValidator.validarAjusteDialogo("-1", "corto")
        assertFalse(diagInvalido.esValido)
        val diagExcedido = MovimientoValidator.validarAjusteDialogo("6000", "Motivo válido largo")
        assertFalse(diagExcedido.esValido)
        val diagCorto = MovimientoValidator.validarAjusteDialogo("5", "corto")
        assertFalse(diagCorto.esValido)
        val diagOk = MovimientoValidator.validarAjusteDialogo("5", "Conteo auditado en bodega")
        assertTrue(diagOk.esValido)

        assertNotNull(MovimientoValidator.validarObservacionesActualizacion("AJUSTE", "corto"))
        assertNotNull(MovimientoValidator.validarObservacionesActualizacion("ENTRADA", "a".repeat(501)))
        assertNull(MovimientoValidator.validarObservacionesActualizacion("ENTRADA", "Recepción conforme"))
    }

    @Test
    fun productoValidatorChecksFieldsAndFiltersCorrectly() {
        val invalido = ProductoValidator.validar(
            codigoBarras = "12",
            codigoInterno = "A",
            nombre = "AB",
            categoria = "",
            precioTexto = "-10",
            stockActualTexto = "-1",
            stockMinimoTexto = "abc",
            tiendaId = 0
        )
        assertFalse(invalido.esValido)
        assertNotNull(invalido.errorCodigoBarras)
        assertNotNull(invalido.errorCodigoInterno)
        assertNotNull(invalido.errorNombre)
        assertNotNull(invalido.errorCategoria)
        assertNotNull(invalido.errorPrecio)
        assertNotNull(invalido.errorStockActual)
        assertNotNull(invalido.errorStockMinimo)
        assertNotNull(invalido.errorTienda)

        val valido = ProductoValidator.validar(
            codigoBarras = "7809998887771",
            codigoInterno = "ELEC-99",
            nombre = "Teclado Mecánico",
            categoria = "Electrónica",
            precioTexto = "45990",
            stockActualTexto = "12",
            stockMinimoTexto = "3",
            tiendaId = 1
        )
        assertTrue(valido.esValido)
        assertEquals(45990.0, valido.precioNumerico!!, 0.01)

        val filtrados = ProductoValidator.filtrarProductos(listOf(sampleProducto), 1, "Parlante")
        assertEquals(1, filtrados.size)
        val sinCoincidencia = ProductoValidator.filtrarProductos(listOf(sampleProducto), 2, "")
        assertEquals(0, sinCoincidencia.size)
        val todosTienda = ProductoValidator.filtrarProductos(listOf(sampleProducto), 0, "")
        assertEquals(1, todosTienda.size)
    }

    @Test
    fun alertaAndServerConfigValidatorsWork() {
        val alertaInvalida = AlertaValidator.validar("0", "ab", "0", "-1", "-1")
        assertFalse(alertaInvalida.esValido)

        val alertaValida = AlertaValidator.validar("5", "Taladro", "1", "2", "5")
        assertTrue(alertaValida.esValido)

        assertNotNull(ServerConfigValidator.validarUrl(ModoConexion.RED_LOCAL_WIFI, ""))
        assertNotNull(ServerConfigValidator.validarUrl(ModoConexion.RED_LOCAL_WIFI, "192.168.1.1"))
        assertNotNull(ServerConfigValidator.validarUrl(ModoConexion.RED_LOCAL_WIFI, "http://"))
        assertNotNull(ServerConfigValidator.validarUrl(ModoConexion.NUBE_CLOUD, "http://insecure.com"))
        assertNull(ServerConfigValidator.validarUrl(ModoConexion.NUBE_CLOUD, "https://bexai.onrender.com/api/"))
        assertNull(ServerConfigValidator.validarUrl(ModoConexion.SOLO_LOCAL_OFFLINE, ""))
        assertEquals("https://bexai.onrender.com/api/", ServerConfig.normalizarUrl("https://bexai.onrender.com"))
        assertEquals(ServerConfig.DEFAULT_EMULATOR_URL, ServerConfig.normalizarUrl("   "))
    }

    @Test
    fun locationUtilsCalculatesDistanceAndSortsStores() {
        val central = TiendaEntity(1, "Central", "TIENDA", "Dir 1", -33.4489, -70.6693)
        val vina = TiendaEntity(2, "Viña", "SUCURSAL", "Dir 2", -33.0153, -71.5509)

        val d = LocationUtils.calcularDistanciaKm(-33.4489, -70.6693, -33.4489, -70.6693)
        assertEquals(0.0, d, 0.001)

        val ordenadas = LocationUtils.ordenarPorCercania(-33.45, -70.67, listOf(vina, central))
        assertEquals(1, ordenadas.first().tienda.id)
        assertTrue(ordenadas.first().distanciaKm < ordenadas.last().distanciaKm)

        assertEquals("450 m", LocationUtils.formatearDistancia(0.45))
        assertEquals("12.3 km", LocationUtils.formatearDistancia(12.34))
    }

    @Test
    fun domainPolymorphismSessionAndDtoMappingsWork() {
        val op = OperadorSistema("OP-01", "Carlos", "op@bexai.cl", RolUsuario.OPERADOR, 2)
        val sup = SupervisorSistema("GER-01", "Roberto", "ger@bexai.cl", RolUsuario.GERENTE)

        assertFalse(op.tieneAccesoPrivilegiado())
        assertTrue(sup.tieneAccesoPrivilegiado())
        assertTrue(op.resumenCredencial().contains("Tienda #2"))
        assertTrue(sup.resumenCredencial().contains("Multi-tienda"))
        assertTrue(sup.nivelPermisos().contains("Elevado"))
        assertTrue(op.nivelPermisos().contains("Estándar"))

        SesionUsuario.iniciarSesion("ger-01", RolUsuario.GERENTE, "Roberto", "ger@bexai.cl", 1)
        assertTrue(SesionUsuario.estaAutenticado)
        assertTrue(SesionUsuario.toPersonaSistema() is SupervisorSistema)
        SesionUsuario.actualizarPerfil("Roberto S.", "rs@bexai.cl", 2, "Providencia")
        assertEquals(2, SesionUsuario.tiendaId)
        SesionUsuario.cerrarSesion()
        assertFalse(SesionUsuario.estaAutenticado)
        SesionUsuario.iniciarSesion("OP-01", RolUsuario.OPERADOR)
        assertTrue(SesionUsuario.toPersonaSistema() is OperadorSistema)

        val ind = IndicadoresEconomicos(950.0, 38500.0, 1020.0, "2026-12-05")
        assertEquals(10.0, ind.convertirClpADolares(9500.0), 0.01)
        assertEquals(0.0, IndicadoresEconomicos(0.0, 0.0, 0.0, "").convertirClpADolares(1000.0), 0.01)

        val dtoResp = MindicadorResponseDto(
            fecha = "2026-12-05T00:00:00Z",
            autor = "mindicador.cl",
            uf = IndicadorItemDto(valor = 38500.0),
            dolar = IndicadorItemDto(valor = 950.0),
            euro = IndicadorItemDto(valor = 1010.0)
        )
        val domainInd = dtoResp.toDomain()
        assertNotNull(domainInd)
        assertEquals(950.0, domainInd!!.dolarObservado, 0.01)
        assertNull(MindicadorResponseDto().toDomain())

        val tienda = TiendaEntity(1, "Central", "TIENDA", "Dir", -33.4, -70.6)
        assertEquals(tienda, TiendaRemoteDto.fromEntity(tienda).toEntity())
        assertEquals(sampleProducto, ProductoRemoteDto.fromEntity(sampleProducto).toEntity())

        val mov = MovimientoEntity(1, 1, 1, "ENTRADA", 10, "2026-01-01T00:00:00Z", "OP-01", "OK")
        assertEquals(mov, MovimientoRemoteDto.fromEntity(mov).toEntity())

        val alerta = AlertaEntity(1, 1, "Parlante", 1, 2, 5, "2026-01-01", false)
        assertEquals(alerta, AlertaRemoteDto.fromEntity(alerta).toEntity())
    }
}
