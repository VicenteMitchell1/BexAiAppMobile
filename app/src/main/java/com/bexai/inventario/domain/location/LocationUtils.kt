package com.bexai.inventario.domain.location

import com.bexai.inventario.data.local.entity.TiendaEntity
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class TiendaConDistancia(
    val tienda: TiendaEntity,
    val distanciaKm: Double
)

object LocationUtils {

    private const val RADIO_TIERRA_KM = 6371.0

    fun calcularDistanciaKm(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return RADIO_TIERRA_KM * c
    }

    fun formatearDistancia(distanciaKm: Double): String {
        return if (distanciaKm < 1.0) {
            "${(distanciaKm * 1000).toInt()} m"
        } else {
            String.format(java.util.Locale.US, "%.1f km", distanciaKm)
        }
    }

    fun ordenarPorCercania(
        latUsuario: Double,
        lonUsuario: Double,
        tiendas: List<TiendaEntity>
    ): List<TiendaConDistancia> {
        return tiendas.map { tienda ->
            TiendaConDistancia(
                tienda = tienda,
                distanciaKm = calcularDistanciaKm(latUsuario, lonUsuario, tienda.latitud, tienda.longitud)
            )
        }.sortedBy { it.distanciaKm }
    }
}
