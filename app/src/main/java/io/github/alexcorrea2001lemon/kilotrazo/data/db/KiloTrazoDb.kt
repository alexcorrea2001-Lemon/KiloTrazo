package io.github.alexcorrea2001lemon.kilotrazo.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [PesoEntity::class, MedidaEntity::class, TipoMedidaEntity::class, CambioEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Conversores::class)
abstract class KiloTrazoDb : RoomDatabase() {
    abstract fun pesos(): PesoDao
    abstract fun medidas(): MedidaDao
    abstract fun tipos(): TipoMedidaDao
    abstract fun cambios(): CambioDao
}
