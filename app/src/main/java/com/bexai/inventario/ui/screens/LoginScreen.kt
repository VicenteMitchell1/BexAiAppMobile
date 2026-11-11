package com.bexai.inventario.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bexai.inventario.data.model.RolUsuario
import com.bexai.inventario.navigation.Destinos
import com.bexai.inventario.ui.components.BotonAccion
import com.bexai.inventario.viewmodel.AuthViewModel
import com.bexai.inventario.viewmodel.InventarioViewModel

@Composable
fun LoginScreen(
    navController: NavController,
    authViewModel: AuthViewModel = viewModel(),
    inventarioViewModel: InventarioViewModel = viewModel()
) {
    val state by authViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val rolSeleccionadoEnum = RolUsuario.desdeClave(state.rolSeleccionado)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Inventory,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Acceso BexAI",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Inventario y Control en Terreno",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Selección de Rol / Perfil de usuario
        Text(
            text = "1. Seleccione su perfil de usuario:",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.Start)
        )
        if (state.errorRol != null) {
            Text(
                text = state.errorRol!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.Start)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        val roles = listOf(
            Triple(RolUsuario.OPERADOR, Icons.Filled.Engineering, "Prefijo: OP-"),
            Triple(RolUsuario.BODEGA, Icons.Filled.Inventory, "Prefijo: BOD- • Requiere PIN"),
            Triple(RolUsuario.VENTAS, Icons.Filled.Storefront, "Prefijo: VEN-"),
            Triple(RolUsuario.GERENTE, Icons.Filled.Business, "Prefijo: GER- • Requiere PIN")
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            roles.forEach { (rol, icono, detalle) ->
                FilterChip(
                    selected = state.rolSeleccionado == rol.clave,
                    onClick = { authViewModel.onRolSeleccionado(rol.clave) },
                    label = {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Text(rol.titulo, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(detalle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    leadingIcon = { Icon(icono, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    colors = FilterChipDefaults.filterChipColors()
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Identificador de Operador (según perfil)
        Text(
            text = "2. Identificación del Operador:",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(6.dp))

        OutlinedTextField(
            value = state.operadorId,
            onValueChange = { authViewModel.onOperadorIdChange(it) },
            label = {
                Text(
                    if (state.rolSeleccionado.isNotBlank()) {
                        "Identificador (${rolSeleccionadoEnum.prefijoId}01)"
                    } else {
                        "Identificador de Operador"
                    }
                )
            },
            placeholder = {
                Text(if (state.rolSeleccionado.isNotBlank()) "${rolSeleccionadoEnum.prefijoId}01" else "Ej: OP-01")
            },
            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
            isError = state.errorOperadorId != null,
            supportingText = {
                if (state.errorOperadorId != null) {
                    Text(state.errorOperadorId!!, color = MaterialTheme.colorScheme.error)
                } else if (state.rolSeleccionado.isNotBlank()) {
                    Text("Debe comenzar con ${rolSeleccionadoEnum.prefijoId} (Formato anonimizado Ley 21.719)")
                }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        // 3. Campo de PIN de seguridad condicional si el rol lo requiere
        if (state.rolSeleccionado.isNotBlank() && rolSeleccionadoEnum.requierePin) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = state.pin,
                onValueChange = { authViewModel.onPinChange(it) },
                label = { Text("PIN de Seguridad (4 dígitos)") },
                placeholder = { Text("Demo: 1234") },
                leadingIcon = { Icon(Icons.Filled.Security, contentDescription = null) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                isError = state.errorPin != null,
                supportingText = {
                    if (state.errorPin != null) {
                        Text(state.errorPin!!, color = MaterialTheme.colorScheme.error)
                    } else {
                        Text("Perfil con privilegios elevados. Ingrese PIN de 4 dígitos (Ej: 1234)")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        BotonAccion(
            texto = "Ingresar al Sistema",
            onClick = {
                if (authViewModel.validarLogin()) {
                    when (state.rolSeleccionado) {
                        "GERENTE" -> navController.navigate(Destinos.PanelGerencial.ruta)
                        "VENTAS" -> navController.navigate(Destinos.PanelVentas.ruta)
                        else -> navController.navigate(Destinos.SelectorTienda.ruta)
                    }
                }
            },
            icono = Icons.Filled.Lock
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Botón para inicializar la base de datos de prueba
        OutlinedButton(
            onClick = {
                inventarioViewModel.cargarDatosDePrueba()
                Toast.makeText(context, "Datos de prueba de BexAI inicializados", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cargar Catálogo Inicial de Prueba")
        }
    }
}
