package com.bexai.inventario.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.bexai.inventario.data.local.dao.AlertaDao
import com.bexai.inventario.data.local.dao.MovimientoDao
import com.bexai.inventario.data.local.dao.ProductoDao
import com.bexai.inventario.data.local.dao.TiendaDao
import com.bexai.inventario.data.local.dao.UsuarioDao
import com.bexai.inventario.data.local.entity.AlertaEntity
import com.bexai.inventario.data.local.entity.MovimientoEntity
import com.bexai.inventario.data.local.entity.ProductoEntity
import com.bexai.inventario.data.local.entity.TiendaEntity
import com.bexai.inventario.data.local.entity.UsuarioEntity

@Database(
    entities = [
        TiendaEntity::class,
        ProductoEntity::class,
        MovimientoEntity::class,
        AlertaEntity::class,
        UsuarioEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun tiendaDao(): TiendaDao
    abstract fun productoDao(): ProductoDao
    abstract fun movimientoDao(): MovimientoDao
    abstract fun alertaDao(): AlertaDao
    abstract fun usuarioDao(): UsuarioDao

    companion object {
        @Volatile
        private var INSTANCIA: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCIA ?: synchronized(this) {
                val instancia = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bexai_inventario_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCIA = instancia
                instancia
            }
        }
    }
}
