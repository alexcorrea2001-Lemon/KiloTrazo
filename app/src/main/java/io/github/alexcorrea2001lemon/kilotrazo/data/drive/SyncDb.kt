package io.github.alexcorrea2001lemon.kilotrazo.data.drive

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.Conflicto
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.PesoHoja
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.aTexto
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.pesoHojaDe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Cómo quedó cada peso en los dos lados la última vez. */
@Entity(tableName = "base")
data class BaseEntity(@PrimaryKey val id: String, val peso: String)

/** null = borrado en ese lado. */
@Entity(tableName = "conflictos")
data class ConflictoEntity(@PrimaryKey val id: String, val movil: String?, val hoja: String?)

@Entity(tableName = "meta")
data class MetaEntity(@PrimaryKey val clave: String, val valor: String)

enum class Meta {
    CUENTA, CARPETA, CARPETA_NOMBRE, HOJA, COPIAS,
    /** El identificador de la pestaña «Peso»: si le cambian el nombre, no se crea otra. */
    PESTANA,
    /** Cuándo se había modificado la hoja la última vez que se leyó entera sin nada pendiente. */
    HOJA_VISTA, RESUMEN,
    ULTIMA, PENDIENTE, ERROR, RECONECTAR, NOTA, AVISOS, FALTAN, RECIBIDO,
    /** Cuándo se hizo la última copia, cuál es, qué llevaba y cuándo se comprobó que seguía valiendo. */
    ULTIMA_COPIA, COPIA, HUELLA_COPIA, COPIA_VISTA,
    SOLO_WIFI,
}

@Dao
abstract class SyncDao {
    @Query("SELECT * FROM base") protected abstract suspend fun leerBase(): List<BaseEntity>
    @Upsert protected abstract suspend fun ponerBase(b: List<BaseEntity>)
    @Query("DELETE FROM base") protected abstract suspend fun vaciarBase()
    @Query("DELETE FROM base WHERE id = :id") protected abstract suspend fun quitarBase(id: String)
    @Query("SELECT * FROM conflictos ORDER BY id") protected abstract fun verConflictos(): Flow<List<ConflictoEntity>>
    @Query("SELECT * FROM conflictos WHERE id = :id") protected abstract suspend fun leerConflicto(id: String): ConflictoEntity?
    @Upsert protected abstract suspend fun ponerConflictos(c: List<ConflictoEntity>)
    @Query("DELETE FROM conflictos") protected abstract suspend fun vaciarConflictos()
    @Query("DELETE FROM conflictos WHERE id = :id") protected abstract suspend fun quitarConflicto(id: String)
    @Query("SELECT * FROM meta") protected abstract fun verMeta(): Flow<List<MetaEntity>>
    @Query("SELECT valor FROM meta WHERE clave = :c") protected abstract suspend fun leerMeta(c: String): String?
    @Upsert protected abstract suspend fun ponerMeta(m: MetaEntity)
    @Query("DELETE FROM meta WHERE clave = :c") protected abstract suspend fun quitarMeta(c: String)
    @Query("DELETE FROM meta WHERE clave != 'SOLO_WIFI'") protected abstract suspend fun vaciarMeta()

    suspend fun base(): Map<String, PesoHoja> = leerBase().associate { it.id to pesoHojaDe(it.peso) }
    fun conflictos(): Flow<List<Conflicto>> = verConflictos().map { l -> l.map { it.aConflicto() } }
    suspend fun conflicto(id: String): Conflicto? = leerConflicto(id)?.aConflicto()
    private fun ConflictoEntity.aConflicto() = Conflicto(id, movil?.let(::pesoHojaDe), hoja?.let(::pesoHojaDe))

    val meta: Flow<Map<Meta, String>> get() = verMeta().map { l -> l.mapNotNull { m -> Meta.entries.firstOrNull { it.name == m.clave }?.let { it to m.valor } }.toMap() }
    suspend fun meta(c: Meta): String? = leerMeta(c.name)
    suspend fun meta(c: Meta, valor: String?) = if (valor == null) quitarMeta(c.name) else ponerMeta(MetaEntity(c.name, valor))

    /** El resultado de una sincronización: todo o nada. */
    @Transaction
    open suspend fun terminar(base: Map<String, PesoHoja>, conflictos: List<Conflicto>) {
        ponerSoloBase(base)
        vaciarConflictos()
        ponerConflictos(conflictos.map { ConflictoEntity(it.id, it.movil?.aTexto(), it.hoja?.aTexto()) })
    }

    @Transaction
    open suspend fun ponerSoloBase(base: Map<String, PesoHoja>) { vaciarBase(); ponerBase(base.map { BaseEntity(it.key, it.value.aTexto()) }) }

    /** Lo que ha llegado de la hoja ya está en el móvil. Se apunta enseguida: si se corta después, no parecerá que lo cambió la persona. */
    @Transaction
    open suspend fun avanzar(cambios: Map<String, PesoHoja?>, renombrados: Set<String>) {
        (renombrados + cambios.filterValues { it == null }.keys).forEach { quitarBase(it) }
        ponerBase(cambios.mapNotNull { (id, p) -> p?.let { BaseEntity(id, it.aTexto()) } })
    }

    /** Se empieza a usar esa hoja. */
    @Transaction
    open suspend fun estrenar(hoja: String, base: Map<String, PesoHoja>) {
        ponerSoloBase(base)
        listOf(Meta.HOJA_VISTA, Meta.RESUMEN, Meta.PESTANA).forEach { quitarMeta(it.name) }
        ponerMeta(MetaEntity(Meta.HOJA.name, hoja))
    }

    /** La base pasa a ser la versión de la hoja: lo que tenga el móvil manda sobre ella. */
    @Transaction
    open suspend fun resuelto(c: Conflicto) {
        if (c.hoja == null) quitarBase(c.id) else ponerBase(listOf(BaseEntity(c.id, c.hoja.aTexto())))
        quitarConflicto(c.id)
    }

    @Transaction
    open suspend fun olvidar() { vaciarBase(); vaciarConflictos(); vaciarMeta() }
}

/** El estado de Drive va en una base de datos aparte, cifrada igual. No entra en las copias y, si se perdiera, bastaría con volver a conectar. */
@Database(entities = [BaseEntity::class, ConflictoEntity::class, MetaEntity::class], version = 1, exportSchema = true)
abstract class SyncDb : RoomDatabase() {
    abstract fun sync(): SyncDao
}
