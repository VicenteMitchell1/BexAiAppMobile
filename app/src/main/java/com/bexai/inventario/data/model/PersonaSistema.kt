package com.bexai.inventario.data.model

/**
 * Contrato base para entidades identificables del dominio BexAI.
 */
interface Identificable {
    val id: Int
}

/**
 * Clase abstracta base que modela a un usuario dentro del ecosistema BexAI.
 * Demuestra herencia y polimorfismo en la capa de dominio/modelo.
 */
abstract class PersonaSistema(
    open val identificador: String,
    open val nombreCompleto: String,
    open val correo: String,
    open val rol: RolUsuario
) {
    abstract fun tieneAccesoPrivilegiado(): Boolean

    open fun resumenCredencial(): String = "$identificador • ${rol.titulo}"

    open fun nivelPermisos(): String =
        if (tieneAccesoPrivilegiado()) "Acceso Elevado (Ajustes y Reportes)" else "Acceso Operativo Estándar"
}

/**
 * Subclase para roles operativos de terreno y ventas en piso.
 */
data class OperadorSistema(
    override val identificador: String,
    override val nombreCompleto: String,
    override val correo: String,
    override val rol: RolUsuario,
    val tiendaAsignadaId: Int = 1
) : PersonaSistema(identificador, nombreCompleto, correo, rol) {

    override fun tieneAccesoPrivilegiado(): Boolean = false

    override fun resumenCredencial(): String =
        "${super.resumenCredencial()} (Tienda #$tiendaAsignadaId)"
}

/**
 * Subclase para roles con privilegios administrativos (Jefe de Bodega y Gerencia).
 */
data class SupervisorSistema(
    override val identificador: String,
    override val nombreCompleto: String,
    override val correo: String,
    override val rol: RolUsuario,
    val puedeAuditarTodasLasTiendas: Boolean = rol == RolUsuario.GERENTE
) : PersonaSistema(identificador, nombreCompleto, correo, rol) {

    override fun tieneAccesoPrivilegiado(): Boolean = true

    override fun resumenCredencial(): String {
        val alcance = if (puedeAuditarTodasLasTiendas) "Multi-tienda" else "Bodega Local"
        return "${super.resumenCredencial()} [$alcance]"
    }
}
