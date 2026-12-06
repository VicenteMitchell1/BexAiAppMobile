package com.bexai.inventario

import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.model.RolUsuario
import com.bexai.inventario.data.remote.ModoConexion
import com.bexai.inventario.data.remote.ServerConfig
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

        val sinPin = AuthValidator.validarLogin("GERENTE", "GER-01", "")
        assertFalse(sinPin.esValido)
        assertNotNull(sinPin.errorPin)

        val ok = AuthValidator.validarLogin("BODEGA", "bod-02", "1234")
        assertTrue(ok.esValido)
        assertEquals("BOD-02", ok.idNormalizado)
        assertEquals(RolUsuario.BODEGA, ok.rol)
    }

    @Test
    fun movimientoValidatorEnforcesRbacAndStockRules() {
        val ajusteDenegado = MovimientoValidator.validarMovimiento(
            producto = sampleProducto,
            tipoMovimiento = "AJUSTE",
            cantidadTexto = "10",
            observaciones = "Ajuste de prueba válido",
            rol = RolUsuario.OPERADOR
        )
        assertFalse(ajusteDenegado.esValido)
        assertNotNull(ajusteDenegado.errorGeneral)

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
    }

    @Test
    fun alertaAndServerConfigValidatorsWork() {
        val alertaInvalida = AlertaValidator.validar("0", "ab", "0", "-1", "-1")
        assertFalse(alertaInvalida.esValido)

        val alertaValida = AlertaValidator.validar("5", "Taladro", "1", "2", "5")
        assertTrue(alertaValida.esValido)

        assertNotNull(ServerConfigValidator.validarUrl(ModoConexion.NUBE_CLOUD, "http://insecure.com"))
        assertNull(ServerConfigValidator.validarUrl(ModoConexion.NUBE_CLOUD, "https://bexai.onrender.com/api/"))
        assertNull(ServerConfigValidator.validarUrl(ModoConexion.SOLO_LOCAL_OFFLINE, ""))
        assertEquals("https://bexai.onrender.com/api/", ServerConfig.normalizarUrl("https://bexai.onrender.com"))
    }
}
