package com.bexai.inventario.viewmodel

import androidx.lifecycle.ViewModel
import com.bexai.inventario.data.model.RolUsuario
import com.bexai.inventario.data.model.SesionUsuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AuthUiState(
    val operadorId: String = "",
    val rolSeleccionado: String = "", // "OPERADOR", "BODEGA", "VENTAS", "GERENTE"
    val pin: String = "",
    val errorOperadorId: String? = null,
    val errorRol: String? = null,
    val errorPin: String? = null,
    val tiendaSeleccionadaId: Int = 0,
    val tiendaSeleccionadaNombre: String = ""
)

class AuthViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onOperadorIdChange(nuevoId: String) {
        _uiState.update { it.copy(operadorId = nuevoId, errorOperadorId = null) }
    }

    fun onPinChange(nuevoPin: String) {
        // Limitar a máximo 4 dígitos numéricos
        if (nuevoPin.length <= 4 && nuevoPin.all { it.isDigit() }) {
            _uiState.update { it.copy(pin = nuevoPin, errorPin = null) }
        }
    }

    fun onRolSeleccionado(rol: String) {
        val rolEnum = RolUsuario.desdeClave(rol)
        _uiState.update { estadoActual ->
            // Si el campo ID está vacío o tiene un prefijo anterior, pre-sugerir el nuevo prefijo
            val nuevoId = if (estadoActual.operadorId.isBlank() ||
                RolUsuario.entries.any { estadoActual.operadorId.equals(it.prefijoId, ignoreCase = true) }
            ) {
                rolEnum.prefijoId
            } else {
                estadoActual.operadorId
            }

            estadoActual.copy(
                rolSeleccionado = rol,
                operadorId = nuevoId,
                errorRol = null,
                errorOperadorId = null,
                errorPin = null
            )
        }
    }

    fun onTiendaSeleccionada(tiendaId: Int, tiendaNombre: String) {
        _uiState.update { it.copy(tiendaSeleccionadaId = tiendaId, tiendaSeleccionadaNombre = tiendaNombre) }
        SesionUsuario.setTienda(tiendaId, tiendaNombre)
    }

    /**
     * Valida el acceso según el perfil de usuario (RBAC):
     * 1. Rol seleccionado obligatorio.
     * 2. Formato de identificador según prefijo reglamentario del perfil (OP-, BOD-, VEN-, GER-).
     * 3. PIN de seguridad de 4 dígitos para perfiles con privilegios elevados (Bodega y Gerencia).
     */
    fun validarLogin(): Boolean {
        var valido = true
        val estado = _uiState.value

        // 1. Validación de rol obligatorio
        if (estado.rolSeleccionado.isBlank()) {
            _uiState.update { it.copy(errorRol = "Seleccione un perfil de usuario para ingresar") }
            return false
        }

        val rol = RolUsuario.desdeClave(estado.rolSeleccionado)

        // 2. Validación de formato de ID de operador por perfil
        val idLimpio = estado.operadorId.trim().uppercase()
        if (idLimpio.isBlank()) {
            _uiState.update { it.copy(errorOperadorId = "El identificador no puede estar vacío") }
            valido = false
        } else if (!idLimpio.startsWith(rol.prefijoId)) {
            _uiState.update {
                it.copy(
                    errorOperadorId = "Para el perfil ${rol.titulo}, el ID debe iniciar con '${rol.prefijoId}' (Ej: ${rol.prefijoId}01)"
                )
            }
            valido = false
        } else if (idLimpio.length < (rol.prefijoId.length + 2)) {
            _uiState.update {
                it.copy(
                    errorOperadorId = "Identificador incompleto. Ingrese al menos 2 dígitos tras '${rol.prefijoId}'"
                )
            }
            valido = false
        }

        // 3. Validación de PIN para roles administrativos
        if (rol.requierePin) {
            if (estado.pin.isBlank()) {
                _uiState.update {
                    it.copy(errorPin = "El perfil ${rol.titulo} exige PIN de seguridad (4 dígitos)")
                }
                valido = false
            } else if (estado.pin.length != 4 || !estado.pin.all { it.isDigit() }) {
                _uiState.update {
                    it.copy(errorPin = "El PIN debe tener exactamente 4 dígitos numéricos")
                }
                valido = false
            }
        }

        // Si todas las validaciones son exitosas, inicializamos la sesión activa
        if (valido) {
            SesionUsuario.iniciarSesion(idLimpio, rol)
        }

        return valido
    }
}
