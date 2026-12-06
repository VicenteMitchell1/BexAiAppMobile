package com.bexai.inventario.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.bexai.inventario.ui.screens.AlertasQuiebreScreen
import com.bexai.inventario.ui.screens.ConsultaClienteScreen
import com.bexai.inventario.ui.screens.EscaneoScreen
import com.bexai.inventario.ui.screens.ExportarReporteScreen
import com.bexai.inventario.ui.screens.HistorialAuditoriaScreen
import com.bexai.inventario.ui.screens.InventarioScreen
import com.bexai.inventario.ui.screens.LoginScreen
import com.bexai.inventario.ui.screens.MapaTiendasScreen
import com.bexai.inventario.ui.screens.PanelGerencialScreen
import com.bexai.inventario.ui.screens.PanelOperativoScreen
import com.bexai.inventario.ui.screens.PanelVentasScreen
import com.bexai.inventario.ui.screens.PerfilUsuarioScreen
import com.bexai.inventario.ui.screens.RecuperarPinScreen
import com.bexai.inventario.ui.screens.RegistroMovimientoScreen
import com.bexai.inventario.ui.screens.RegistroUsuarioScreen
import com.bexai.inventario.ui.screens.SelectorTiendaScreen
import com.bexai.inventario.ui.screens.SplashScreen

@Composable
fun AppNavigation(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Destinos.Splash.ruta
    ) {
        composable(route = Destinos.Splash.ruta) {
            SplashScreen(navController)
        }
        composable(route = Destinos.Login.ruta) {
            LoginScreen(navController)
        }
        composable(route = Destinos.RegistroUsuario.ruta) {
            RegistroUsuarioScreen(navController)
        }
        composable(route = Destinos.RecuperarPin.ruta) {
            RecuperarPinScreen(navController)
        }
        composable(route = Destinos.PerfilUsuario.ruta) {
            PerfilUsuarioScreen(navController)
        }
        composable(route = Destinos.SelectorTienda.ruta) {
            SelectorTiendaScreen(navController)
        }
        composable(route = Destinos.PanelOperativo.ruta) {
            PanelOperativoScreen(navController)
        }
        composable(route = Destinos.PanelVentas.ruta) {
            PanelVentasScreen(navController)
        }
        composable(route = Destinos.PanelGerencial.ruta) {
            PanelGerencialScreen(navController)
        }
        composable(route = Destinos.Inventario.ruta) {
            InventarioScreen(navController)
        }
        composable(route = Destinos.Escaneo.ruta) {
            EscaneoScreen(navController)
        }
        composable(
            route = Destinos.RegistroMovimiento.ruta,
            arguments = listOf(
                navArgument("productoId") { type = NavType.IntType },
                navArgument("tiendaId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val productoId = backStackEntry.arguments?.getInt("productoId") ?: 0
            val tiendaId = backStackEntry.arguments?.getInt("tiendaId") ?: 0
            RegistroMovimientoScreen(navController, productoId, tiendaId)
        }
        composable(route = Destinos.ConsultaCliente.ruta) {
            ConsultaClienteScreen(navController)
        }
        composable(route = Destinos.AlertasQuiebre.ruta) {
            AlertasQuiebreScreen(navController)
        }
        composable(route = Destinos.HistorialAuditoria.ruta) {
            HistorialAuditoriaScreen(navController)
        }
        composable(route = Destinos.ExportarReporte.ruta) {
            ExportarReporteScreen(navController)
        }
        composable(route = Destinos.MapaTiendas.ruta) {
            MapaTiendasScreen(navController)
        }
    }
}
