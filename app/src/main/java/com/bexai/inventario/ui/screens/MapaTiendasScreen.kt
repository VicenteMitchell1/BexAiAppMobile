package com.bexai.inventario.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bexai.inventario.domain.location.LocationUtils
import com.bexai.inventario.ui.theme.StockEntrada
import com.bexai.inventario.viewmodel.InventarioViewModel
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapaTiendasScreen(
    navController: NavController,
    inventarioViewModel: InventarioViewModel = viewModel()
) {
    val tiendas by inventarioViewModel.tiendas.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var ubicacionUsuario by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var estadoGps by remember { mutableStateOf("Buscando permisos GPS...") }
    var tienePermisoGps by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    // Configurar política de OSMDroid
    val sharedPrefs = context.getSharedPreferences("bexai_osm_pref", 0)
    Configuration.getInstance().load(context, sharedPrefs)
    Configuration.getInstance().userAgentValue = "BexAI_Inventario_v2026"

    val mapView = remember { MapView(context) }

    @SuppressLint("MissingPermission")
    fun obtenerUbicacionActual() {
        estadoGps = "Obteniendo coordenadas GPS..."
        val cts = CancellationTokenSource()
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    ubicacionUsuario = location.latitude to location.longitude
                    estadoGps = "GPS activo (${String.format(java.util.Locale.US, "%.4f, %.4f", location.latitude, location.longitude)})"
                    mapView.controller.animateTo(GeoPoint(location.latitude, location.longitude))
                    mapView.controller.setZoom(13.0)
                } else {
                    fusedLocationClient.lastLocation.addOnSuccessListener { ultima ->
                        if (ultima != null) {
                            ubicacionUsuario = ultima.latitude to ultima.longitude
                            estadoGps = "Última ubicación GPS (${String.format(java.util.Locale.US, "%.4f, %.4f", ultima.latitude, ultima.longitude)})"
                        } else {
                            estadoGps = "GPS sin señal actual. Mostrando red de tiendas."
                        }
                    }
                }
            }
            .addOnFailureListener { e ->
                estadoGps = "No se pudo obtener GPS: ${e.message ?: "error"}"
            }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        val concedido = permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        tienePermisoGps = concedido
        if (concedido) {
            obtenerUbicacionActual()
        } else {
            estadoGps = "Permiso de ubicación denegado. Tocando una sucursal se centra el mapa."
            Toast.makeText(context, "Permiso GPS denegado", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (tienePermisoGps) {
            obtenerUbicacionActual()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    val tiendasOrdenadas = remember(tiendas, ubicacionUsuario) {
        val pos = ubicacionUsuario
        if (pos != null) {
            LocationUtils.ordenarPorCercania(pos.first, pos.second, tiendas)
        } else {
            tiendas.map { com.bexai.inventario.domain.location.TiendaConDistancia(it, -1.0) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Red de Sucursales y Bodegas") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (tienePermisoGps) {
                                obtenerUbicacionActual()
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        }
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = "Mi ubicación GPS")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .animateContentSize()
        ) {
            // Banner de estado GPS nativo
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (ubicacionUsuario != null) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GpsFixed,
                            contentDescription = null,
                            tint = if (ubicacionUsuario != null) StockEntrada else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = estadoGps,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    AssistChip(
                        onClick = {
                            if (tienePermisoGps) {
                                obtenerUbicacionActual()
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        label = { Text(if (tienePermisoGps) "Actualizar" else "Activar GPS") }
                    )
                }
            }

            // Mapa interactivo OSMDroid
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = {
                        mapView.apply {
                            setTileSource(TileSourceFactory.MAPNIK)
                            setMultiTouchControls(true)
                            controller.setZoom(11.0)
                            controller.setCenter(GeoPoint(-33.4489, -70.6693))
                        }
                    },
                    update = { view ->
                        view.overlays.clear()
                        for (tienda in tiendas) {
                            val marker = Marker(view)
                            marker.position = GeoPoint(tienda.latitud, tienda.longitud)
                            marker.title = "${tienda.nombre} (${tienda.tipo})"
                            marker.snippet = tienda.direccion
                            view.overlays.add(marker)
                        }
                        ubicacionUsuario?.let { (lat, lon) ->
                            val userMarker = Marker(view)
                            userMarker.position = GeoPoint(lat, lon)
                            userMarker.title = "Mi Ubicación Actual (GPS)"
                            userMarker.snippet = "Operador en terreno"
                            userMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            view.overlays.add(userMarker)
                        }
                        view.invalidate()
                    }
                )
            }

            Text(
                text = if (ubicacionUsuario != null) {
                    "Sucursales ordenadas por cercanía GPS:"
                } else {
                    "Sucursales y Bodegas Habilitadas:"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                itemsIndexed(tiendasOrdenadas, key = { _, item -> item.tienda.id }) { index, item ->
                    val tienda = item.tienda
                    val esMasCercana = ubicacionUsuario != null && index == 0

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                mapView.controller.animateTo(GeoPoint(tienda.latitud, tienda.longitud))
                                mapView.controller.setZoom(15.0)
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (esMasCercana) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = if (esMasCercana) StockEntrada else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = tienda.nombre,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    AnimatedVisibility(visible = esMasCercana) {
                                        Text(
                                            text = " • Más cercana",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = StockEntrada
                                        )
                                    }
                                }
                                Text(
                                    text = "${tienda.tipo} • ${tienda.direccion}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (item.distanciaKm >= 0.0) {
                                    Text(
                                        text = "Distancia GPS: ${LocationUtils.formatearDistancia(item.distanciaKm)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Text(
                                text = "Ver ➔",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
