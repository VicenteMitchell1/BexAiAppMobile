package com.bexai.inventario.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bexai.inventario.data.local.AppDatabase
import com.bexai.inventario.data.model.RolUsuario
import com.bexai.inventario.data.model.SesionUsuario
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.repository.AuthRepository
import com.bexai.inventario.data.repository.IAuthRepository
import com.bexai.inventario.domain.validation.AuthValidator
import com.bexai.inventario.navigation.Destinos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val operadorId: String = "",
    val rolSeleccionado: String = "", // "OPERADOR", "BODEGA", "VENTAS", "GERENTE"
    val pin: String = "",
    val errorOperadorId: String? = null,
    val errorRol: String? = null,
    val errorPin: String? = null,
    val errorGeneral: String? = null,
    val esCargando: Boolean = false,
    val tiendaSeleccionadaId: Int = 0,
    val tiendaSeleccionadaNombre: String = ""
)

data class RegistroUiState(
    val rolSeleccionado: String = RolUsuario.OPERADOR.clave,
    val operadorId: String = RolUsuario.OPERADOR.prefijoId,
    val nombreCompleto: String = "",
    val correo: String = "",
    val pin: String = "",
    val confirmarPin: String = "",
    val tiendaId: Int = 1,
    val errorRol: String? = null,
    val errorOperadorId: String? = null,
    val errorNombre: String? = null,
    val errorCorreo: String? = null,
    val errorPin: String? = null,
    val errorConfirmarPin: String? = null,
    val errorGeneral: String? = null,
    val mensajeExito: String? = null,
    val esCargando: Boolean = false
)

data class RecuperacionPinUiState(
    val operadorId: String = "",
    val correo: String = "",
    val nuevoPin: String = "",
    val confirmarPin: String = "",
    val errorOperadorId: String? = null,
    val errorCorreo: String? = null,
    val errorNuevoPin: String? = null,
    val errorConfirmarPin: String? = null,
    val errorGeneral: String? = null,
    val mensajeExito: String? = null,
    val esCargando: Boolean = false
)

data class PerfilUiState(
    val operadorId: String = "",
    val rol: RolUsuario = RolUsuario.OPERADOR,
    val nombreCompleto: String = "",
    val correo: String = "",
    val tiendaAsignadaId: Int = 1,
    val nuevoPin: String = "",
    val confirmarPin: String = "",
    val errorNombre: String? = null,
    val errorCorreo: String? = null,
    val errorPin: String? = null,
    val errorConfirmarPin: String? = null,
    val errorGeneral: String? = null,
    val mensajeExito: String? = null,
    val esCargando: Boolean = false
)

class AuthViewModel(
    application: Application,
    private val authRepository: IAuthRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        AuthRepository(AppDatabase.getDatabase(application).usuarioDao())
    )

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _registroState = MutableStateFlow(RegistroUiState())
    val registroState: StateFlow<RegistroUiState> = _registroState.asStateFlow()

    private val _recuperacionState = MutableStateFlow(RecuperacionPinUiState())
    val recuperacionState: StateFlow<RecuperacionPinUiState> = _recuperacionState.asStateFlow()

    private val _perfilState = MutableStateFlow(PerfilUiState())
    val perfilState: StateFlow<PerfilUiState> = _perfilState.asStateFlow()

    // ---------- Login ----------

    fun onOperadorIdChange(nuevoId: String) {
        _uiState.update { it.copy(operadorId = nuevoId, errorOperadorId = null, errorGeneral = null) }
    }

    fun onPinChange(nuevoPin: String) {
        if (AuthValidator.esPinValidoInput(nuevoPin)) {
            _uiState.update { it.copy(pin = nuevoPin, errorPin = null, errorGeneral = null) }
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
                errorPin = null,
                errorGeneral = null
            )
        }
    }

    fun onTiendaSeleccionada(tiendaId: Int, tiendaNombre: String) {
        _uiState.update { it.copy(tiendaSeleccionadaId = tiendaId, tiendaSeleccionadaNombre = tiendaNombre) }
        SesionUsuario.setTienda(tiendaId, tiendaNombre)
    }

    fun iniciarSesion(onExito: (String) -> Unit) {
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
                errorPin = resultado.errorPin,
                errorGeneral = null
            )
        }

        val rol = resultado.rol
        if (!resultado.esValido || rol == null) return

        viewModelScope.launch {
            _uiState.update { it.copy(esCargando = true, errorGeneral = null) }
            when (val authRes = authRepository.autenticar(rol, resultado.idNormalizado, estado.pin)) {
                is OperacionResultado.Exito -> {
                    val usuario = authRes.datos
                    SesionUsuario.iniciarSesion(
                        operadorId = usuario.operadorId,
                        rol = RolUsuario.desdeClave(usuario.rolClave),
                        nombreCompleto = usuario.nombreCompleto,
                        correo = usuario.correo,
                        tiendaId = usuario.tiendaAsignadaId
                    )
                    _uiState.update { it.copy(esCargando = false) }
                    onExito(destinoPostLogin())
                }
                is OperacionResultado.Error -> {
                    _uiState.update {
                        it.copy(
                            esCargando = false,
                            errorGeneral = authRes.mensaje
                        )
                    }
                }
            }
        }
    }

    fun destinoPostLogin(): String {
        return when (_uiState.value.rolSeleccionado) {
            "GERENTE" -> Destinos.PanelGerencial.ruta
            "VENTAS" -> Destinos.PanelVentas.ruta
            else -> Destinos.SelectorTienda.ruta
        }
    }

    // ---------- Registro ----------

    fun onRegistroRolChange(rol: String) {
        val rolEnum = RolUsuario.desdeClave(rol)
        _registroState.update { actual ->
            val nuevoId = if (actual.operadorId.isBlank() ||
                RolUsuario.entries.any { actual.operadorId.equals(it.prefijoId, ignoreCase = true) }
            ) {
                rolEnum.prefijoId
            } else {
                actual.operadorId
            }
            actual.copy(
                rolSeleccionado = rol,
                operadorId = nuevoId,
                errorRol = null,
                errorOperadorId = null,
                errorGeneral = null
            )
        }
    }

    fun onRegistroOperadorIdChange(v: String) =
        _registroState.update { it.copy(operadorId = v, errorOperadorId = null, errorGeneral = null) }

    fun onRegistroNombreChange(v: String) =
        _registroState.update { it.copy(nombreCompleto = v, errorNombre = null, errorGeneral = null) }

    fun onRegistroCorreoChange(v: String) =
        _registroState.update { it.copy(correo = v, errorCorreo = null, errorGeneral = null) }

    fun onRegistroPinChange(v: String) {
        if (AuthValidator.esPinValidoInput(v)) {
            _registroState.update { it.copy(pin = v, errorPin = null, errorGeneral = null) }
        }
    }

    fun onRegistroConfirmarPinChange(v: String) {
        if (AuthValidator.esPinValidoInput(v)) {
            _registroState.update { it.copy(confirmarPin = v, errorConfirmarPin = null, errorGeneral = null) }
        }
    }

    fun onRegistroTiendaChange(tiendaId: Int) =
        _registroState.update { it.copy(tiendaId = tiendaId) }

    fun limpiarMensajesRegistro() {
        _registroState.update { it.copy(mensajeExito = null, errorGeneral = null) }
    }

    fun registrarUsuario() {
        val reg = _registroState.value
        val validacion = AuthValidator.validarRegistro(
            rolSeleccionado = reg.rolSeleccionado,
            operadorId = reg.operadorId,
            nombreCompleto = reg.nombreCompleto,
            correo = reg.correo,
            pin = reg.pin,
            confirmarPin = reg.confirmarPin
        )

        if (!validacion.esValido || validacion.rol == null) {
            _registroState.update {
                it.copy(
                    errorRol = validacion.errorRol,
                    errorOperadorId = validacion.errorOperadorId,
                    errorNombre = validacion.errorNombre,
                    errorCorreo = validacion.errorCorreo,
                    errorPin = validacion.errorPin,
                    errorConfirmarPin = validacion.errorConfirmarPin
                )
            }
            return
        }

        viewModelScope.launch {
            _registroState.update { it.copy(esCargando = true, errorGeneral = null) }
            when (val res = authRepository.registrarUsuario(
                operadorId = validacion.idNormalizado,
                nombreCompleto = reg.nombreCompleto.trim(),
                correo = validacion.correoNormalizado,
                rol = validacion.rol,
                pin = reg.pin,
                tiendaAsignadaId = reg.tiendaId
            )) {
                is OperacionResultado.Exito -> {
                    _registroState.update {
                        RegistroUiState(mensajeExito = res.mensaje)
                    }
                    _uiState.update {
                        it.copy(
                            rolSeleccionado = res.datos.rolClave,
                            operadorId = res.datos.operadorId,
                            pin = ""
                        )
                    }
                }
                is OperacionResultado.Error -> {
                    _registroState.update {
                        it.copy(esCargando = false, errorGeneral = res.mensaje)
                    }
                }
            }
        }
    }

    // ---------- Recuperación de PIN ----------

    fun onRecuperarIdChange(v: String) =
        _recuperacionState.update { it.copy(operadorId = v, errorOperadorId = null, errorGeneral = null) }

    fun onRecuperarCorreoChange(v: String) =
        _recuperacionState.update { it.copy(correo = v, errorCorreo = null, errorGeneral = null) }

    fun onRecuperarNuevoPinChange(v: String) {
        if (AuthValidator.esPinValidoInput(v)) {
            _recuperacionState.update { it.copy(nuevoPin = v, errorNuevoPin = null, errorGeneral = null) }
        }
    }

    fun onRecuperarConfirmarPinChange(v: String) {
        if (AuthValidator.esPinValidoInput(v)) {
            _recuperacionState.update { it.copy(confirmarPin = v, errorConfirmarPin = null, errorGeneral = null) }
        }
    }

    fun limpiarMensajesRecuperacion() {
        _recuperacionState.update { it.copy(mensajeExito = null, errorGeneral = null) }
    }

    fun recuperarPin() {
        val rec = _recuperacionState.value
        val validacion = AuthValidator.validarRecuperacionPin(
            operadorId = rec.operadorId,
            correo = rec.correo,
            nuevoPin = rec.nuevoPin,
            confirmarPin = rec.confirmarPin
        )

        if (!validacion.esValido) {
            _recuperacionState.update {
                it.copy(
                    errorOperadorId = validacion.errorOperadorId,
                    errorCorreo = validacion.errorCorreo,
                    errorNuevoPin = validacion.errorNuevoPin,
                    errorConfirmarPin = validacion.errorConfirmarPin
                )
            }
            return
        }

        viewModelScope.launch {
            _recuperacionState.update { it.copy(esCargando = true, errorGeneral = null) }
            when (val res = authRepository.recuperarPin(
                operadorId = validacion.idNormalizado,
                correo = validacion.correoNormalizado,
                nuevoPin = rec.nuevoPin
            )) {
                is OperacionResultado.Exito -> {
                    _recuperacionState.update {
                        RecuperacionPinUiState(mensajeExito = res.mensaje)
                    }
                }
                is OperacionResultado.Error -> {
                    _recuperacionState.update {
                        it.copy(esCargando = false, errorGeneral = res.mensaje)
                    }
                }
            }
        }
    }

    // ---------- Edición de Perfil ----------

    fun cargarPerfilActual() {
        val opId = SesionUsuario.operadorId
        viewModelScope.launch {
            _perfilState.update { it.copy(esCargando = true, errorGeneral = null) }
            val user = authRepository.obtenerUsuarioPorId(opId)
            if (user != null) {
                _perfilState.update {
                    PerfilUiState(
                        operadorId = user.operadorId,
                        rol = RolUsuario.desdeClave(user.rolClave),
                        nombreCompleto = user.nombreCompleto,
                        correo = user.correo,
                        tiendaAsignadaId = user.tiendaAsignadaId
                    )
                }
            } else {
                _perfilState.update {
                    PerfilUiState(
                        operadorId = SesionUsuario.operadorId,
                        rol = SesionUsuario.rolActual,
                        nombreCompleto = SesionUsuario.nombreCompleto,
                        correo = SesionUsuario.correo,
                        tiendaAsignadaId = SesionUsuario.tiendaId.coerceAtLeast(1)
                    )
                }
            }
        }
    }

    fun onPerfilNombreChange(v: String) =
        _perfilState.update { it.copy(nombreCompleto = v, errorNombre = null, errorGeneral = null) }

    fun onPerfilCorreoChange(v: String) =
        _perfilState.update { it.copy(correo = v, errorCorreo = null, errorGeneral = null) }

    fun onPerfilTiendaChange(tiendaId: Int) =
        _perfilState.update { it.copy(tiendaAsignadaId = tiendaId) }

    fun onPerfilNuevoPinChange(v: String) {
        if (AuthValidator.esPinValidoInput(v)) {
            _perfilState.update { it.copy(nuevoPin = v, errorPin = null, errorGeneral = null) }
        }
    }

    fun onPerfilConfirmarPinChange(v: String) {
        if (AuthValidator.esPinValidoInput(v)) {
            _perfilState.update { it.copy(confirmarPin = v, errorConfirmarPin = null, errorGeneral = null) }
        }
    }

    fun limpiarMensajesPerfil() {
        _perfilState.update { it.copy(mensajeExito = null, errorGeneral = null) }
    }

    fun guardarPerfil(nombreTiendaSeleccionada: String = SesionUsuario.tiendaNombre) {
        val p = _perfilState.value
        val validacion = AuthValidator.validarEdicionPerfil(
            nombreCompleto = p.nombreCompleto,
            correo = p.correo,
            nuevoPinOpcional = p.nuevoPin,
            confirmarPinOpcional = p.confirmarPin
        )

        if (!validacion.esValido) {
            _perfilState.update {
                it.copy(
                    errorNombre = validacion.errorNombre,
                    errorCorreo = validacion.errorCorreo,
                    errorPin = validacion.errorPin,
                    errorConfirmarPin = validacion.errorConfirmarPin
                )
            }
            return
        }

        viewModelScope.launch {
            _perfilState.update { it.copy(esCargando = true, errorGeneral = null) }
            when (val res = authRepository.actualizarPerfil(
                operadorId = p.operadorId,
                nombreCompleto = p.nombreCompleto.trim(),
                correo = p.correo.trim().lowercase(),
                tiendaAsignadaId = p.tiendaAsignadaId,
                nuevoPinOpcional = p.nuevoPin.takeIf { it.isNotBlank() }
            )) {
                is OperacionResultado.Exito -> {
                    val u = res.datos
                    SesionUsuario.actualizarPerfil(
                        nombreCompleto = u.nombreCompleto,
                        correo = u.correo,
                        tiendaId = u.tiendaAsignadaId,
                        tiendaNombre = nombreTiendaSeleccionada.ifBlank { "Tienda #${u.tiendaAsignadaId}" }
                    )
                    _perfilState.update {
                        it.copy(
                            esCargando = false,
                            nuevoPin = "",
                            confirmarPin = "",
                            mensajeExito = res.mensaje
                        )
                    }
                }
                is OperacionResultado.Error -> {
                    _perfilState.update {
                        it.copy(esCargando = false, errorGeneral = res.mensaje)
                    }
                }
            }
        }
    }
}
