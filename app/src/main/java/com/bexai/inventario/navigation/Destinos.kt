package com.bexai.inventario.navigation

sealed class Destinos(val ruta: String) {
    object Splash : Destinos("splash")
    object Login : Destinos("login")
    object RegistroUsuario : Destinos("registro_usuario")
    object RecuperarPin : Destinos("recuperar_pin")
    object PerfilUsuario : Destinos("perfil_usuario")
    object SelectorTienda : Destinos("selector_tienda")
    object PanelOperativo : Destinos("panel_operativo")
    object PanelVentas : Destinos("panel_ventas")
    object PanelGerencial : Destinos("panel_gerencial")
    object Inventario : Destinos("inventario")
    object Escaneo : Destinos("escaneo")
    object RegistroMovimiento : Destinos("registro_movimiento/{productoId}/{tiendaId}") {
        fun crearRuta(productoId: Int, tiendaId: Int) = "registro_movimiento/$productoId/$tiendaId"
    }
    object ConsultaCliente : Destinos("consulta_cliente")
    object AlertasQuiebre : Destinos("alertas_quiebre")
    object HistorialAuditoria : Destinos("historial_auditoria")
    object ExportarReporte : Destinos("exportar_reporte")
    object MapaTiendas : Destinos("mapa_tiendas")
}
