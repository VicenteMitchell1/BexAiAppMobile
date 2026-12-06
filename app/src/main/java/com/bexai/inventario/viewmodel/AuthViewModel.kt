package com.bexai.inventario.viewmodel

import androidx.lifecycle.ViewModel
import com.bexai.inventario.data.model.RolUsuario
import com.bexai.inventario.data.model.SesionUsuario
import com.bexai.inventario.domain.validation.AuthValidator
import com.bexai.inventario.navigation.Destinos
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
        if (AuthValidator.esPinValidoInput(nuevoPin)) {
            _uiState.update { it.copy(pin = nuevoPin, errorPin = null) }
        }
    }

    fun onRolSeleccionado(rol: String) {
        val rolEnum = RolUsuario.desdeClave(rol)
        _uiState.update { estadoActual ->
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

    fun validarLogin(): Boolean {
        val estado = _uiState.value
        val resultado = AuthValidator.validarLogin(
            rolSeleccionado = estado.rolSeleccionado,
            operadorId = estado.operadorId,
            pin = estado.pin
        )

        _uiState.update {
            it.copy(
                errorRol = resultado.errorRol,
                errorOperadorId = resultado.errorOperadorId,
                errorPin = resultado.errorPin
            )
        }

        if (resultado.esValido && resultado.rol != null) {
            SesionUsuario.iniciarSesion(resultado.idNormalizado, resultado.rol)
            return true
        }
        return false
    }

    fun destinoPostLogin(): String {
        return when (_uiState.value.rolSeleccionado) {
            "GERENTE" -> Destinos.PanelGerencial.ruta
            "VENTAS" -> Destinos.PanelVentas.ruta
            else -> Destinos.SelectorTienda.ruta
        }
    }
}
