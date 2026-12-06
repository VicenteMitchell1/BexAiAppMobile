package com.bexai.inventario.domain.validation

import com.bexai.inventario.data.model.RolUsuario

data class AuthValidationResult(
    val esValido: Boolean,
    val idNormalizado: String = "",
    val rol: RolUsuario? = null,
    val errorRol: String? = null,
    val errorOperadorId: String? = null,
    val errorPin: String? = null
)

object AuthValidator {

    fun validarLogin(
        rolSeleccionado: String,
        operadorId: String,
        pin: String
    ): AuthValidationResult {
        if (rolSeleccionado.isBlank()) {
            return AuthValidationResult(
                esValido = false,
                errorRol = "Seleccione un perfil de usuario para ingresar"
            )
        }

        val rol = RolUsuario.desdeClave(rolSeleccionado)
        val idLimpio = operadorId.trim().uppercase()

        var errorOperador: String? = null
        if (idLimpio.isBlank()) {
            errorOperador = "El identificador no puede estar vacío"
        } else if (!idLimpio.startsWith(rol.prefijoId)) {
            errorOperador = "Para el perfil ${rol.titulo}, el ID debe iniciar con '${rol.prefijoId}' (Ej: ${rol.prefijoId}01)"
        } else if (idLimpio.length < (rol.prefijoId.length + 2)) {
            errorOperador = "Identificador incompleto. Ingrese al menos 2 dígitos tras '${rol.prefijoId}'"
        }

        var errorPin: String? = null
        if (rol.requierePin) {
            if (pin.isBlank()) {
                errorPin = "El perfil ${rol.titulo} exige PIN de seguridad (4 dígitos)"
            } else if (pin.length != 4 || !pin.all { it.isDigit() }) {
                errorPin = "El PIN debe tener exactamente 4 dígitos numéricos"
            }
        }

        val esValido = errorOperador == null && errorPin == null
        return AuthValidationResult(
            esValido = esValido,
            idNormalizado = idLimpio,
            rol = rol,
            errorOperadorId = errorOperador,
            errorPin = errorPin
        )
    }

    fun esPinValidoInput(nuevoPin: String): Boolean =
        nuevoPin.length <= 4 && nuevoPin.all { it.isDigit() }
}
