package io.github.alexcorrea2001lemon.kilotrazo.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalTime

/**
 * Un peso. [fechaActiva] es la fecha mientras el registro está activo y nula en la papelera. Su índice único hace
 * que la propia base de datos impida dos pesos activos el mismo día.
 */
@Entity(tableName = "pesos", indices = [Index("fecha"), Index("fechaActiva", unique = true)])
data class PesoEntity(
    @PrimaryKey val id: String,
    val fecha: LocalDate,
    val hora: LocalTime?,
    val gramos: Int,
    val notas: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val fechaActiva: LocalDate? = fecha,
)

/** Cintura, pecho… y las que cree la persona. [clave] es el nombre sin tildes ni mayúsculas, para no repetirlo. */
@Entity(tableName = "tipos_medida", indices = [Index("clave", unique = true)])
data class TipoMedidaEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val clave: String,
    val orden: Int,
    val visible: Boolean,
    val predefinido: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)

/** Una medida corporal. [claveActiva] une tipo y fecha mientras está activa: solo cabe una de cada tipo al día. */
@Entity(tableName = "medidas", indices = [Index("tipoId"), Index("fecha"), Index("claveActiva", unique = true)])
data class MedidaEntity(
    @PrimaryKey val id: String,
    val tipoId: String,
    val fecha: LocalDate,
    val hora: LocalTime?,
    val decimasMm: Int,
    val notas: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val claveActiva: String? = claveMedida(tipoId, fecha),
)

enum class Origen { MOVIL, ORDENADOR, IMPORTACION, RESTAURACION }

/** Qué cambió en un registro. Los valores van en gramos o décimas de milímetro para mostrarlos en cualquier unidad. */
@Entity(tableName = "cambios", indices = [Index("entidadId")])
data class CambioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entidadId: String,
    val campo: String,
    val antes: String?,
    val despues: String?,
    val origen: Origen,
    val momento: Long,
)

fun claveMedida(tipoId: String, fecha: LocalDate): String = "$tipoId|${fecha.toEpochDay()}"

// Borrar y recuperar cambian siempre a la vez la marca de borrado y la columna única. No hay otra forma de hacerlo.
fun PesoEntity.borrado(ms: Long) = copy(deletedAt = ms, updatedAt = ms, fechaActiva = null)
fun PesoEntity.recuperado(ms: Long) = copy(deletedAt = null, updatedAt = ms, fechaActiva = fecha)
fun MedidaEntity.borrado(ms: Long) = copy(deletedAt = ms, updatedAt = ms, claveActiva = null)
fun MedidaEntity.recuperado(ms: Long) = copy(deletedAt = null, updatedAt = ms, claveActiva = claveMedida(tipoId, fecha))
