package com.bexai.inventario.data.repository

import com.bexai.inventario.data.model.IndicadoresEconomicos
import com.bexai.inventario.data.remote.OperacionResultado
import com.bexai.inventario.data.remote.external.IndicadoresApiService
import com.bexai.inventario.data.remote.external.IndicadoresRetrofitClient

/**
 * Repositorio para consultar indicadores económicos públicos (UF, USD, EUR) desde mindicador.cl.
 */
class IndicadoresRepository(
    private val apiProvider: () -> IndicadoresApiService = { IndicadoresRetrofitClient.api }
) : BaseRepository(nombreModulo = "IndicadoresExternos"), IIndicadoresRepository {

    override suspend fun obtenerIndicadoresDelDia(): OperacionResultado<IndicadoresEconomicos> {
        return ejecutarLlamadaRemota(
            servicioNombre = "mindicador.cl",
            llamada = { apiProvider().obtenerIndicadores() },
            onExito = { dto ->
                val domain = dto.toDomain()
                    ?: throw IllegalStateException("Respuesta incompleta de API externa")
                domain to "Indicadores actualizados desde ${domain.fuente}"
            }
        )
    }
}
