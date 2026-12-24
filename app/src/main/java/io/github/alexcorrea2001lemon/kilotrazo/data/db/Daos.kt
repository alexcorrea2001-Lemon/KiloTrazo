package io.github.alexcorrea2001lemon.kilotrazo.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

// Aquí no se usa @Upsert: si chocara con un índice único, Room lo tomaría por una actualización y el registro se
// perdería sin avisar. Insertar y actualizar por separado falla siempre que algo no cabe.

@Dao
interface PesoDao {
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun guardarNuevo(p: PesoEntity)
    @Update(onConflict = OnConflictStrategy.ABORT) suspend fun actualizar(p: PesoEntity)
    @Query("SELECT * FROM pesos WHERE id = :id") suspend fun obtener(id: String): PesoEntity?
    @Query("SELECT * FROM pesos WHERE fechaActiva = :f") suspend fun activoEn(f: LocalDate): PesoEntity?
    @Query("SELECT * FROM pesos WHERE fechaActiva IS NOT NULL ORDER BY fecha DESC") fun activos(): Flow<List<PesoEntity>>
    @Query("SELECT * FROM pesos WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC") fun borrados(): Flow<List<PesoEntity>>

    /** El más próximo en días; a igual distancia, el anterior. */
    @Query("SELECT * FROM pesos WHERE fechaActiva IS NOT NULL AND id != :excepto ORDER BY ABS(fecha - :f), fecha LIMIT 1")
    suspend fun masCercano(f: LocalDate, excepto: String): PesoEntity?

    @Query("SELECT * FROM pesos") suspend fun volcar(): List<PesoEntity>
    @Query("UPDATE pesos SET id = :nuevo WHERE id = :id") suspend fun cambiarId(id: String, nuevo: String)
    @Query("UPDATE pesos SET fechaActiva = NULL WHERE id IN (:ids)") suspend fun liberar(ids: List<String>)
    @Query("DELETE FROM pesos WHERE id IN (:ids)") suspend fun eliminar(ids: List<String>)
    @Query("DELETE FROM pesos WHERE id IN (:ids) AND deletedAt IS NOT NULL") suspend fun eliminarBorrados(ids: List<String>)
    @Query("SELECT id FROM pesos WHERE deletedAt < :limite") suspend fun borradosAntesDe(limite: Long): List<String>
    @Query("DELETE FROM pesos") suspend fun vaciar()
}

@Dao
interface MedidaDao {
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun guardarNueva(m: MedidaEntity)
    @Update(onConflict = OnConflictStrategy.ABORT) suspend fun actualizar(m: MedidaEntity)
    @Query("SELECT * FROM medidas WHERE id = :id") suspend fun obtener(id: String): MedidaEntity?
    @Query("SELECT * FROM medidas WHERE claveActiva = :clave") suspend fun activa(clave: String): MedidaEntity?
    @Query("SELECT * FROM medidas WHERE claveActiva IS NOT NULL AND fecha = :f") suspend fun activasEn(f: LocalDate): List<MedidaEntity>
    @Query("SELECT * FROM medidas WHERE claveActiva IS NOT NULL ORDER BY fecha DESC") fun activas(): Flow<List<MedidaEntity>>
    @Query("SELECT * FROM medidas WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC") fun borradas(): Flow<List<MedidaEntity>>
    /** Cuenta también las de la papelera. */
    @Query("SELECT COUNT(*) FROM medidas WHERE tipoId = :tipoId") suspend fun cuantasDe(tipoId: String): Int

    @Query("SELECT * FROM medidas") suspend fun volcar(): List<MedidaEntity>
    @Query("UPDATE medidas SET claveActiva = NULL WHERE id IN (:ids)") suspend fun liberar(ids: List<String>)
    @Query("DELETE FROM medidas WHERE id IN (:ids)") suspend fun eliminar(ids: List<String>)
    @Query("DELETE FROM medidas WHERE id IN (:ids) AND deletedAt IS NOT NULL") suspend fun eliminarBorradas(ids: List<String>)
    @Query("SELECT id FROM medidas WHERE deletedAt < :limite") suspend fun borradasAntesDe(limite: Long): List<String>
    @Query("DELETE FROM medidas") suspend fun vaciar()
}

@Dao
interface TipoMedidaDao {
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun guardarNuevo(t: TipoMedidaEntity)
    @Update(onConflict = OnConflictStrategy.ABORT) suspend fun actualizar(t: TipoMedidaEntity)
    @Query("SELECT * FROM tipos_medida WHERE id = :id") suspend fun obtener(id: String): TipoMedidaEntity?
    @Query("SELECT * FROM tipos_medida WHERE clave = :clave") suspend fun conClave(clave: String): TipoMedidaEntity?
    @Query("SELECT * FROM tipos_medida ORDER BY orden, createdAt") fun todos(): Flow<List<TipoMedidaEntity>>
    @Query("SELECT * FROM tipos_medida ORDER BY orden, createdAt") suspend fun volcar(): List<TipoMedidaEntity>
    @Query("DELETE FROM tipos_medida WHERE id = :id") suspend fun eliminar(id: String)
    @Query("DELETE FROM tipos_medida") suspend fun vaciar()
}

@Dao
interface CambioDao {
    @Insert suspend fun insertar(c: List<CambioEntity>)
    @Query("SELECT * FROM cambios WHERE entidadId = :entidadId ORDER BY momento DESC, id DESC") fun de(entidadId: String): Flow<List<CambioEntity>>
    @Query("SELECT * FROM cambios ORDER BY id") suspend fun volcar(): List<CambioEntity>
    @Query("UPDATE cambios SET entidadId = :nuevo WHERE entidadId = :id") suspend fun cambiarId(id: String, nuevo: String)
    @Query("DELETE FROM cambios WHERE entidadId IN (:ids)") suspend fun eliminarDe(ids: List<String>)
    /** Los de registros que ya no existen. */
    @Query("DELETE FROM cambios WHERE entidadId NOT IN (SELECT id FROM pesos) AND entidadId NOT IN (SELECT id FROM medidas)") suspend fun eliminarHuerfanos()
    @Query("DELETE FROM cambios") suspend fun vaciar()
}
