package io.github.alexcorrea2001lemon.kilotrazo.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.ClaveLocal
import io.github.alexcorrea2001lemon.kilotrazo.data.db.ClaveDb
import io.github.alexcorrea2001lemon.kilotrazo.data.db.KiloTrazoDb
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.AvisoCambios
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DbModule {
    /** Cifrada con SQLCipher. Nunca se usa la migración destructiva: si faltara una migración, es mejor que falle a perder datos. */
    @Provides
    @Singleton
    fun db(@ApplicationContext context: Context): KiloTrazoDb {
        System.loadLibrary("sqlcipher")
        return Room.databaseBuilder(context, KiloTrazoDb::class.java, ClaveDb.BASE)
            .openHelperFactory(SupportOpenHelperFactory(ClaveDb.obtener(context)))
            .build()
    }

    @Provides
    fun claveLocal(@ApplicationContext context: Context): ClaveLocal = ClaveLocal { ClaveDb.obtener(context) }

    /** La sincronización con Drive (versión 0.3) escuchará aquí los cambios. */
    @Provides
    fun aviso(): AvisoCambios = AvisoCambios {}
}
