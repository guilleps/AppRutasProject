package com.nuevacalifornia.rutas.data.local

import androidx.room3.Database
import androidx.room3.RoomDatabase
import com.nuevacalifornia.rutas.data.local.dao.CensuraDao
import com.nuevacalifornia.rutas.data.local.dao.ChoferDao
import com.nuevacalifornia.rutas.data.local.dao.ComentarioDao
import com.nuevacalifornia.rutas.data.local.dao.HorarioDao
import com.nuevacalifornia.rutas.data.local.dao.RutaDao
import com.nuevacalifornia.rutas.data.local.dao.TarifaDao
import com.nuevacalifornia.rutas.data.local.dao.UnidadDao
import com.nuevacalifornia.rutas.data.local.dao.UsuarioDao
import com.nuevacalifornia.rutas.data.local.entity.ChoferEntity
import com.nuevacalifornia.rutas.data.local.entity.ComentarioEntity
import com.nuevacalifornia.rutas.data.local.entity.HorarioEntity
import com.nuevacalifornia.rutas.data.local.entity.PalabraCensuradaEntity
import com.nuevacalifornia.rutas.data.local.entity.PuntoRutaEntity
import com.nuevacalifornia.rutas.data.local.entity.RutaEntity
import com.nuevacalifornia.rutas.data.local.entity.TarifaEntity
import com.nuevacalifornia.rutas.data.local.entity.UnidadEntity
import com.nuevacalifornia.rutas.data.local.entity.UsuarioEntity

/**
 * Base local (D8). Al cambiar el esquema: subir [version], agregar una migración
 * y versionar el JSON generado en `app/schemas/`.
 */
@Database(
    entities = [
        UsuarioEntity::class,
        RutaEntity::class,
        PuntoRutaEntity::class,
        HorarioEntity::class,
        TarifaEntity::class,
        ChoferEntity::class,
        UnidadEntity::class,
        ComentarioEntity::class,
        PalabraCensuradaEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class RutasDatabase : RoomDatabase() {
    abstract fun usuarioDao(): UsuarioDao
    abstract fun rutaDao(): RutaDao
    abstract fun horarioDao(): HorarioDao
    abstract fun tarifaDao(): TarifaDao
    abstract fun choferDao(): ChoferDao
    abstract fun unidadDao(): UnidadDao
    abstract fun comentarioDao(): ComentarioDao
    abstract fun censuraDao(): CensuraDao

    companion object {
        const val NOMBRE = "rutas.db"
    }
}
