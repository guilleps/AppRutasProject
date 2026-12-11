package com.nuevacalifornia.rutas.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import androidx.room3.Relation

/*
 * Tablas de la base local. Las reglas de unicidad del dominio se refuerzan con índices únicos
 * y las relaciones con claves foráneas, para que la base nunca quede inconsistente.
 */

@Entity(
    tableName = "usuarios",
    indices = [Index(value = ["correo"], unique = true), Index(value = ["celular"], unique = true)],
)
data class UsuarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val apellido: String,
    val correo: String,
    val celular: String,
    val rol: String,
    @ColumnInfo(name = "foto_uri") val fotoUri: String?,
    /** Hash PBKDF2 con sal; nunca se guarda la contraseña en texto plano. */
    @ColumnInfo(name = "hash_contrasena") val hashContrasena: String,
)

@Entity(tableName = "rutas", indices = [Index(value = ["letra"], unique = true)])
data class RutaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val letra: String,
    val nombre: String,
    @ColumnInfo(name = "color_hex") val colorHex: String,
)

@Entity(
    tableName = "puntos_ruta",
    foreignKeys = [
        ForeignKey(
            entity = RutaEntity::class,
            parentColumns = ["id"],
            childColumns = ["ruta_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["ruta_id", "sentido", "orden"], unique = true)],
)
data class PuntoRutaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "ruta_id") val rutaId: Long,
    val sentido: String,
    val orden: Int,
    val latitud: Double,
    val longitud: Double,
)

data class RutaConPuntos(
    @Embedded val ruta: RutaEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["ruta_id"])
    val puntos: List<PuntoRutaEntity>,
)

@Entity(
    tableName = "horarios",
    foreignKeys = [
        ForeignKey(
            entity = RutaEntity::class,
            parentColumns = ["id"],
            childColumns = ["ruta_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["ruta_id"], unique = true)],
)
data class HorarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "ruta_id") val rutaId: Long,
    /** Minutos desde la medianoche (0–1439). */
    @ColumnInfo(name = "primer_bus_min") val primerBusMinutos: Int,
    @ColumnInfo(name = "ultimo_bus_min") val ultimoBusMinutos: Int,
    @ColumnInfo(name = "frecuencia_min") val frecuenciaMinutos: Int,
)

@Entity(
    tableName = "tarifas",
    foreignKeys = [
        ForeignKey(
            entity = RutaEntity::class,
            parentColumns = ["id"],
            childColumns = ["ruta_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["ruta_id", "tipo"], unique = true)],
)
data class TarifaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "ruta_id") val rutaId: Long,
    val tipo: String,
    @ColumnInfo(name = "precio_centimos") val precioCentimos: Int,
    val descripcion: String,
    val restriccion: String?,
)

@Entity(
    tableName = "choferes",
    indices = [Index(value = ["dni"], unique = true), Index(value = ["numero_licencia"], unique = true)],
)
data class ChoferEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val apellido: String,
    val dni: String,
    @ColumnInfo(name = "numero_licencia") val numeroLicencia: String,
    @ColumnInfo(name = "categoria_licencia") val categoriaLicencia: String,
)

@Entity(
    tableName = "unidades",
    foreignKeys = [
        ForeignKey(
            entity = RutaEntity::class,
            parentColumns = ["id"],
            childColumns = ["ruta_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = ChoferEntity::class,
            parentColumns = ["id"],
            childColumns = ["chofer_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["numero"], unique = true),
        Index(value = ["placa"], unique = true),
        Index(value = ["chofer_id"], unique = true),
        Index(value = ["ruta_id"]),
    ],
)
data class UnidadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val numero: String,
    val placa: String,
    val capacidad: Int,
    @ColumnInfo(name = "ruta_id") val rutaId: Long?,
    @ColumnInfo(name = "chofer_id") val choferId: Long?,
)

@Entity(
    tableName = "comentarios",
    foreignKeys = [
        ForeignKey(
            entity = RutaEntity::class,
            parentColumns = ["id"],
            childColumns = ["ruta_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = UsuarioEntity::class,
            parentColumns = ["id"],
            childColumns = ["usuario_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["ruta_id"]), Index(value = ["usuario_id"])],
)
data class ComentarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "ruta_id") val rutaId: Long,
    @ColumnInfo(name = "usuario_id") val usuarioId: Long?,
    val autor: String,
    val texto: String,
    @ColumnInfo(name = "fecha_epoch_ms") val fechaEpochMs: Long,
)

@Entity(tableName = "palabras_censuradas")
data class PalabraCensuradaEntity(
    @PrimaryKey val palabra: String,
)
