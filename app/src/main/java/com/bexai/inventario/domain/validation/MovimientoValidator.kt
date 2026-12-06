package com.bexai.inventario.domain.validation

import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.model.RolUsuario

data class MovimientoValidationResult(
    val esValido: Boolean,
    val cantidadNumerica: Int? = null,
    val errorGeneral: String? = null,
    val errorCantidad: String? = null,
    val errorObservaciones: String? = null
)

data class AjusteValidationResult(
    val esValido: Boolean,
    val cantidadNumerica: Int? = null,
    val errorCantidad: String? = null,
    val errorObservaciones: String? = null
)

object MovimientoValidator {

    const val LIMITE_OPERACION = 5000
    const val MIN_OBS_AJUSTE = 10

    fun validarMovimiento(
        producto: ProductoEntity?,
        tipoMovimiento: String,
        cantidadTexto: String,
        observaciones: String,
        rol: RolUsuario
    ): MovimientoValidationResult {
        if (producto == null) {
            return MovimientoValidationResult(
                esValido = false,
                errorGeneral = "No se ha cargado un producto"
            )
        }

        val tipo = tipoMovimiento.trim().uppercase()

        if (tipo == "AJUSTE" && !rol.puedeRealizarAjustes) {
            return MovimientoValidationResult(
                esValido = false,
                errorGeneral = "Acceso denegado: El perfil '${rol.titulo}' no tiene privilegios para realizar Ajuste Directo de stock. Operación reservada para Jefe de Bodega o Gerencia."
            )
        }

        val cantidadInt = cantidadTexto.trim().toIntOrNull()
        val minimoPermitido = if (tipo == "AJUSTE" || tipo == "CONTEO") 0 else 1

        if (cantidadInt == null || cantidadInt < minimoPermitido) {
            val mensaje = if (minimoPermitido == 0) {
                "Ingrese una cantidad numérica válida (≥ 0)"
            } else {
                "Ingrese una cantidad numérica mayor a 0"
            }
            return MovimientoValidationResult(esValido = false, errorCantidad = mensaje)
        }

        if (cantidadInt > LIMITE_OPERACION) {
            return MovimientoValidationResult(
                esValido = false,
                errorCantidad = "La cantidad excede el límite permitido por operación (máx. 5.000 unidades)"
            )
        }

        if (tipo == "SALIDA" && cantidadInt > producto.stockActual) {
            return MovimientoValidationResult(
                esValido = false,
                errorCantidad = "Stock insuficiente en tienda. Disponible: ${producto.stockActual} unidades"
            )
        }

        if (tipo == "AJUSTE" && observaciones.trim().length < MIN_OBS_AJUSTE) {
            return MovimientoValidationResult(
                esValido = false,
                errorObservaciones = "Los ajustes directos exigen justificar el motivo (mínimo $MIN_OBS_AJUSTE caracteres)"
            )
        }

        return MovimientoValidationResult(
            esValido = true,
            cantidadNumerica = cantidadInt
        )
    }

    fun validarAjusteDialogo(
        cantidadTexto: String,
        observaciones: String
    ): AjusteValidationResult {
        val cantidadInt = cantidadTexto.trim().toIntOrNull()
        if (cantidadInt == null || cantidadInt < 0) {
            return AjusteValidationResult(
                esValido = false,
                errorCantidad = "Ingrese una cantidad válida (≥ 0)"
            )
        }
        if (cantidadInt > LIMITE_OPERACION) {
            return AjusteValidationResult(
                esValido = false,
                errorCantidad = "La cantidad excede el límite permitido (máx. 5.000 un.)"
            )
        }
        if (observaciones.trim().length < MIN_OBS_AJUSTE) {
            return AjusteValidationResult(
                esValido = false,
                errorObservaciones = "El ajuste exige justificar el motivo (mín. $MIN_OBS_AJUSTE caracteres)"
            )
        }
        return AjusteValidationResult(
            esValido = true,
            cantidadNumerica = cantidadInt
        )
    }

    fun validarObservacionesActualizacion(
        tipoMovimiento: String,
        observaciones: String
    ): String? {
        val limpias = observaciones.trim()
        if (tipoMovimiento.equals("AJUSTE", ignoreCase = true) && limpias.length < MIN_OBS_AJUSTE) {
            return "Los ajustes directos requieren al menos $MIN_OBS_AJUSTE caracteres de justificación"
        }
        if (limpias.length > 500) {
            return "Las observaciones no pueden exceder 500 caracteres"
        }
        return null
    }
}
