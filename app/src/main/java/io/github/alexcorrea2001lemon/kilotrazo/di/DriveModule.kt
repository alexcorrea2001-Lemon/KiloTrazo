package io.github.alexcorrea2001lemon.kilotrazo.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.alexcorrea2001lemon.kilotrazo.BuildConfig
import io.github.alexcorrea2001lemon.kilotrazo.data.db.ClaveDb
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.AbrirNube
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.ApiGoogle
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.AvisoDrive
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.CuentaGoogle
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.PermisoGoogle
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.SyncDao
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.SyncDb
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.AvisoCambios
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DriveModule {
    @Provides
    @Singleton
    fun sync(@ApplicationContext context: Context): SyncDao {
        System.loadLibrary("sqlcipher")
        return Room.databaseBuilder(context, SyncDb::class.java, ClaveDb.BASE_DRIVE).openHelperFactory(SupportOpenHelperFactory(ClaveDb.obtener(context))).build().sync()
    }

    @Provides
    fun nube(cliente: OkHttpClient, cuenta: PermisoGoogle): AbrirNube = AbrirNube { correo -> ApiGoogle(cliente, BuildConfig.APPLICATION_ID, { renovar -> cuenta.token(correo, renovar) }) }

    @Provides
    fun permiso(c: CuentaGoogle): PermisoGoogle = c

    /** Cada cambio en los registros se guarda en Drive un poco después, si está conectado. */
    @Provides
    fun aviso(a: AvisoDrive): AvisoCambios = a
}
