package io.github.alexcorrea2001lemon.kilotrazo.data

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.db.ClaveDb
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class ClaveDbTest {
    private val ctx: Application get() = ApplicationProvider.getApplicationContext()
    private val base get() = ctx.getDatabasePath(ClaveDb.BASE).apply { parentFile!!.mkdirs() }
    private val clave get() = File(ctx.noBackupFilesDir, "db.key").apply { parentFile!!.mkdirs() }

    @Test fun laPrimeraVezSePuedeAbrir() = assertTrue(ClaveDb.sePuedeAbrir(ctx) { ByteArray(32) })

    /** Crear otra clave haría ilegibles los datos: no se debe ni intentar. */
    @Test fun conDatosPeroSinClaveNoSeCreaOtra() {
        base.writeText("datos")
        var pedida = false
        assertFalse(ClaveDb.sePuedeAbrir(ctx) { pedida = true; ByteArray(32) })
        assertFalse(pedida)
    }

    @Test fun siAndroidHaPerdidoLaClaveSeSabe() {
        base.writeText("datos"); clave.writeText("clave")
        assertFalse(ClaveDb.sePuedeAbrir(ctx) { error("clave perdida") })
        assertTrue(ClaveDb.sePuedeAbrir(ctx) { ByteArray(32) })
    }

    @Test fun empezarDeCeroApartaLosDatosSinBorrarlos() {
        base.writeText("datos"); File(base.path + "-wal").writeText("diario"); clave.writeText("clave")
        val donde = ClaveDb.apartar(ctx, 1_234)
        assertFalse(base.exists())
        assertFalse(clave.exists())
        assertEquals(setOf("db.key", "kilotrazo.db", "kilotrazo.db-wal"), donde.list()!!.toSet())
        assertEquals("datos", File(donde, "kilotrazo.db").readText())
        assertTrue(ClaveDb.sePuedeAbrir(ctx) { ByteArray(32) })
    }
}
