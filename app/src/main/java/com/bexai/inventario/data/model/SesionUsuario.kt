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

    var tiendaId: Int = 1
        private set

    var tiendaNombre: String = "Tienda Central Santiago"
        private set

    val estaAutenticado: Boolean
        get() = operadorId.isNotBlank()

    fun iniciarSesion(operadorId: String, rol: RolUsuario) {
        this.operadorId = operadorId.trim().uppercase()
        this.rolActual = rol
    }

    fun setTienda(id: Int, nombre: String) {
        this.tiendaId = id
        this.tiendaNombre = nombre
    }

    fun cerrarSesion() {
        operadorId = ""
        rolActual = RolUsuario.OPERADOR
        tiendaId = 0
        tiendaNombre = ""
    }
}
