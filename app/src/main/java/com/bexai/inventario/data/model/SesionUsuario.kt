package com.bexai.inventario.data.model

/**
 * Representa los diferentes perfiles o roles de usuario en el sistema BexAI.
 * Define los prefijos requeridos de identificador y los privilegios de cada perfil.
 */
enum class RolUsuario(
    val clave: String,
    val titulo: String,
    val prefijoId: String,
    val requierePin: Boolean = false,
    val puedeRealizarAjustes: Boolean = false,
    val puedeExportarReportes: Boolean = false
) {
    OPERADOR(
        clave = "OPERADOR",
        titulo = "Operador / Reponedor",
        prefijoId = "OP-",
        requierePin = false,
        puedeRealizarAjustes = false,
        puedeExportarReportes = false
    ),
    BODEGA(
        clave = "BODEGA",
        titulo = "Jefe de Bodega",
        prefijoId = "BOD-",
        requierePin = true,
        puedeRealizarAjustes = true,
        puedeExportarReportes = true
    ),
    VENTAS(
        clave = "VENTAS",
        titulo = "Personal de Tienda",
        prefijoId = "VEN-",
        requierePin = false,
        puedeRealizarAjustes = false,
        puedeExportarReportes = false
    ),
    GERENTE(
        clave = "GERENTE",
        titulo = "Gerencia / Administrador",
        prefijoId = "GER-",
        requierePin = true,
        puedeRealizarAjustes = true,
        puedeExportarReportes = true
    );

    companion object {
        fun desdeClave(clave: String): RolUsuario {
            return entries.find { it.clave.equals(clave, ignoreCase = true) } ?: OPERADOR
        }
    }
}

/**
 * Gestor singleton de la sesión de usuario activa en la aplicación.
 * Mantiene la identidad del operador y su perfil para auditoría y validación de permisos.
 */
object SesionUsuario {
    var operadorId: String = "OP-01"
        private set

    var rolActual: RolUsuario = RolUsuario.OPERADOR
        private set

    var nombreCompleto: String = "Operador BexAI"
        private set

    var correo: String = "operador@bexai.cl"
        private set

    var tiendaId: Int = 1
        private set

    var tiendaNombre: String = "Tienda Central Santiago"
        private set

    val estaAutenticado: Boolean
        get() = operadorId.isNotBlank()

    fun iniciarSesion(
        operadorId: String,
        rol: RolUsuario,
        nombreCompleto: String = "",
        correo: String = "",
        tiendaId: Int? = null
    ) {
        val idNorm = operadorId.trim().uppercase()
        this.operadorId = idNorm
        this.rolActual = rol
        this.nombreCompleto = nombreCompleto.ifBlank { "${rol.titulo} ($idNorm)" }
        this.correo = correo.ifBlank { "${idNorm.lowercase()}@bexai.cl" }
        if (tiendaId != null && tiendaId > 0) {
            this.tiendaId = tiendaId
        }
    }

    fun actualizarPerfil(nombreCompleto: String, correo: String, tiendaId: Int, tiendaNombre: String) {
        this.nombreCompleto = nombreCompleto.trim()
        this.correo = correo.trim()
        if (tiendaId > 0) {
            this.tiendaId = tiendaId
            this.tiendaNombre = tiendaNombre
        }
    }

    fun setTienda(id: Int, nombre: String) {
        this.tiendaId = id
        this.tiendaNombre = nombre
    }

    fun toPersonaSistema(): PersonaSistema {
        return if (rolActual.puedeRealizarAjustes) {
            SupervisorSistema(
                identificador = operadorId,
                nombreCompleto = nombreCompleto,
                correo = correo,
                rol = rolActual
            )
        } else {
            OperadorSistema(
                identificador = operadorId,
                nombreCompleto = nombreCompleto,
                correo = correo,
                rol = rolActual,
                tiendaAsignadaId = tiendaId.coerceAtLeast(1)
            )
        }
    }

    fun cerrarSesion() {
        operadorId = ""
        rolActual = RolUsuario.OPERADOR
        nombreCompleto = ""
        correo = ""
        tiendaId = 0
        tiendaNombre = ""
    }
}
