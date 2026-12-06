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

data class RegistroValidationResult(
    val esValido: Boolean,
    val idNormalizado: String = "",
    val correoNormalizado: String = "",
    val rol: RolUsuario? = null,
    val errorRol: String? = null,
    val errorOperadorId: String? = null,
    val errorNombre: String? = null,
    val errorCorreo: String? = null,
    val errorPin: String? = null,
    val errorConfirmarPin: String? = null
)

data class RecuperacionValidationResult(
    val esValido: Boolean,
    val idNormalizado: String = "",
    val correoNormalizado: String = "",
    val errorOperadorId: String? = null,
    val errorCorreo: String? = null,
    val errorNuevoPin: String? = null,
    val errorConfirmarPin: String? = null
)

data class PerfilValidationResult(
    val esValido: Boolean,
    val errorNombre: String? = null,
    val errorCorreo: String? = null,
    val errorPin: String? = null,
    val errorConfirmarPin: String? = null
)

object AuthValidator {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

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

        val errorOperador = validarIdPorRol(rol, idLimpio)

        var errorPin: String? = null
        if (rol.requierePin || pin.isNotBlank()) {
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

    fun validarRegistro(
        rolSeleccionado: String,
        operadorId: String,
        nombreCompleto: String,
        correo: String,
        pin: String,
        confirmarPin: String
    ): RegistroValidationResult {
        if (rolSeleccionado.isBlank()) {
            return RegistroValidationResult(
                esValido = false,
                errorRol = "Seleccione el perfil del nuevo operador"
            )
        }

        val rol = RolUsuario.desdeClave(rolSeleccionado)
        val idLimpio = operadorId.trim().uppercase()
        val correoLimpio = correo.trim().lowercase()

        val errId = validarIdPorRol(rol, idLimpio)
        val errNombre = validarNombre(nombreCompleto)
        val errCorreo = validarCorreo(correoLimpio)
        val errPin = validarPinObligatorio(pin)
        val errConfirmar = if (errPin == null && pin != confirmarPin) {
            "Los códigos PIN no coinciden"
        } else null

        val ok = listOf(errId, errNombre, errCorreo, errPin, errConfirmar).all { it == null }
        return RegistroValidationResult(
            esValido = ok,
            idNormalizado = idLimpio,
            correoNormalizado = correoLimpio,
            rol = rol,
            errorOperadorId = errId,
            errorNombre = errNombre,
            errorCorreo = errCorreo,
            errorPin = errPin,
            errorConfirmarPin = errConfirmar
        )
    }

    fun validarRecuperacionPin(
        operadorId: String,
        correo: String,
        nuevoPin: String,
        confirmarPin: String
    ): RecuperacionValidationResult {
        val idLimpio = operadorId.trim().uppercase()
        val correoLimpio = correo.trim().lowercase()

        val errId = if (idLimpio.length < 4) "Ingrese el identificador completo (Ej: BOD-01)" else null
        val errCorreo = validarCorreo(correoLimpio)
        val errPin = validarPinObligatorio(nuevoPin)
        val errConfirm = if (errPin == null && nuevoPin != confirmarPin) {
            "La confirmación del PIN no coincide"
        } else null

        val ok = listOf(errId, errCorreo, errPin, errConfirm).all { it == null }
        return RecuperacionValidationResult(
            esValido = ok,
            idNormalizado = idLimpio,
            correoNormalizado = correoLimpio,
            errorOperadorId = errId,
            errorCorreo = errCorreo,
            errorNuevoPin = errPin,
            errorConfirmarPin = errConfirm
        )
    }

    fun validarEdicionPerfil(
        nombreCompleto: String,
        correo: String,
        nuevoPinOpcional: String,
        confirmarPinOpcional: String
    ): PerfilValidationResult {
        val errNombre = validarNombre(nombreCompleto)
        val errCorreo = validarCorreo(correo.trim().lowercase())
        var errPin: String? = null
        var errConfirm: String? = null

        if (nuevoPinOpcional.isNotBlank() || confirmarPinOpcional.isNotBlank()) {
            errPin = validarPinObligatorio(nuevoPinOpcional)
            if (errPin == null && nuevoPinOpcional != confirmarPinOpcional) {
                errConfirm = "Los códigos PIN no coinciden"
            }
        }

        val ok = listOf(errNombre, errCorreo, errPin, errConfirm).all { it == null }
        return PerfilValidationResult(
            esValido = ok,
            errorNombre = errNombre,
            errorCorreo = errCorreo,
            errorPin = errPin,
            errorConfirmarPin = errConfirm
        )
    }

    private fun validarIdPorRol(rol: RolUsuario, idLimpio: String): String? {
        return when {
            idLimpio.isBlank() -> "El identificador no puede estar vacío"
            !idLimpio.startsWith(rol.prefijoId) ->
                "Para el perfil ${rol.titulo}, el ID debe iniciar con '${rol.prefijoId}' (Ej: ${rol.prefijoId}01)"
            idLimpio.length < (rol.prefijoId.length + 2) ->
                "Identificador incompleto. Ingrese al menos 2 dígitos tras '${rol.prefijoId}'"
            else -> null
        }
    }

    private fun validarNombre(nombre: String): String? {
        val limpio = nombre.trim()
        return when {
            limpio.isBlank() -> "El nombre completo es obligatorio"
            limpio.length < 3 -> "Ingrese al menos 3 caracteres"
            else -> null
        }
    }

    private fun validarCorreo(correo: String): String? {
        return when {
            correo.isBlank() -> "El correo corporativo es obligatorio"
            !EMAIL_REGEX.matches(correo) -> "Ingrese un correo válido (ej: usuario@bexai.cl)"
            else -> null
        }
    }

    private fun validarPinObligatorio(pin: String): String? {
        return when {
            pin.isBlank() -> "El PIN de 4 dígitos es obligatorio"
            pin.length != 4 || !pin.all { it.isDigit() } -> "El PIN debe tener exactamente 4 dígitos numéricos"
            else -> null
        }
    }

    fun esPinValidoInput(nuevoPin: String): Boolean =
        nuevoPin.length <= 4 && nuevoPin.all { it.isDigit() }
}
