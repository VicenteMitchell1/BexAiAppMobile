package com.bexai.inventario.data.repository

import com.bexai.inventario.data.local.entity.AlertaEntity
import com.bexai.inventario.data.local.entity.MovimientoEntity
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.local.entity.TiendaEntity
import com.bexai.inventario.data.local.entity.UsuarioEntity
import com.bexai.inventario.data.model.IndicadoresEconomicos
import com.bexai.inventario.data.model.RolUsuario
import com.bexai.inventario.data.remote.OperacionResultado
import kotlinx.coroutines.flow.Flow

interface IAuthRepository {
    suspend fun asegurarUsuariosBase()
    suspend fun autenticar(rol: RolUsuario, operadorId: String, pin: String): OperacionResultado<UsuarioEntity>
    suspend fun registrarUsuario(
        operadorId: String,
        nombreCompleto: String,
        correo: String,
        rol: RolUsuario,
        pin: String,
        tiendaAsignadaId: Int
    ): OperacionResultado<UsuarioEntity>
    suspend fun recuperarPin(
        operadorId: String,
        correo: String,
        nuevoPin: String
    ): OperacionResultado<UsuarioEntity>
    suspend fun obtenerUsuarioPorId(operadorId: String): UsuarioEntity?
    suspend fun actualizarPerfil(
        operadorId: String,
        nombreCompleto: String,
        correo: String,
        tiendaAsignadaId: Int,
        nuevoPinOpcional: String?
    ): OperacionResultado<UsuarioEntity>
}

interface IInventarioRepository {
    fun listarTiendas(): Flow<List<TiendaEntity>>
    fun listarTiendasLocales(): Flow<List<TiendaEntity>>
    suspend fun sincronizarTiendas(): Boolean
    fun listarTodosLosProductos(): Flow<List<ProductoEntity>>
    fun listarProductosPorTienda(tiendaId: Int): Flow<List<ProductoEntity>>
    fun productosConQuiebre(): Flow<List<ProductoEntity>>
    suspend fun buscarPorCodigoYTienda(codigo: String, tiendaId: Int): ProductoEntity?
    suspend fun buscarPorCodigo(codigo: String): List<ProductoEntity>
    suspend fun obtenerProductoPorId(id: Int): ProductoEntity?
    suspend fun crearProducto(producto: ProductoEntity): OperacionResultado<ProductoEntity>
    suspend fun actualizarProducto(producto: ProductoEntity): OperacionResultado<ProductoEntity>
    suspend fun eliminarProducto(producto: ProductoEntity): OperacionResultado<Unit>
    suspend fun sincronizarProductos(tiendaId: Int): Boolean
    suspend fun cargarDatosDePrueba(tiendas: List<TiendaEntity>, productos: List<ProductoEntity>)
}

interface IMovimientosRepository {
    fun listarRecientes(): Flow<List<MovimientoEntity>>
    fun listarPorTienda(tiendaId: Int): Flow<List<MovimientoEntity>>
    fun listarTodos(): Flow<List<MovimientoEntity>>
    suspend fun registrarMovimiento(
        producto: ProductoEntity,
        tipoMovimiento: String,
        cantidad: Int,
        operadorId: String,
        observaciones: String = ""
    ): OperacionResultado<MovimientoEntity>
    suspend fun actualizarObservaciones(movimientoId: Int, observaciones: String): OperacionResultado<MovimientoEntity>
    suspend fun eliminarMovimiento(movimiento: MovimientoEntity): OperacionResultado<Unit>
}

interface IAlertasRepository {
    fun listarAlertas(): Flow<List<AlertaEntity>>
    suspend fun crearAlerta(alerta: AlertaEntity): OperacionResultado<AlertaEntity>
    suspend fun cambiarEstadoResuelta(alerta: AlertaEntity, resuelta: Boolean): OperacionResultado<AlertaEntity>
    suspend fun eliminarAlerta(alerta: AlertaEntity): OperacionResultado<Unit>
}

interface IIndicadoresRepository {
    suspend fun obtenerIndicadoresDelDia(): OperacionResultado<IndicadoresEconomicos>
}
