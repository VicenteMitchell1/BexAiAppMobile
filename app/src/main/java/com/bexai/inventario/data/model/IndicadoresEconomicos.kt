package com.bexai.inventario.data.model

data class IndicadoresEconomicos(
    val dolarObservado: Double,
    val ufValor: Double,
    val euroValor: Double,
    val fechaActualizacion: String,
    val fuente: String = "mindicador.cl"
) {
    fun convertirClpADolares(montoClp: Double): Double {
        if (dolarObservado <= 0.0) return 0.0
        return montoClp / dolarObservado
    }
}
