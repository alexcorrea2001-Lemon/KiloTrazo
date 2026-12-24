package io.github.alexcorrea2001lemon.kilotrazo.data

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.db.ClaveDb
import io.github.alexcorrea2001lemon.kilotrazo.data.db.ClaveMaestra
import java.io.File
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class ClaveDbTest {
    /** Hace de Android Keystore. */
    private class Falsa : ClaveMaestra {
        var clave: SecretKey? = null
        var responde = true
        var creadas = 0
        override fun existente() = if (responde) clave else null
        override fun crear(): SecretKey { creadas++; return SecretKeySpec(ByteArray(32) { creadas.toByte() }, "AES").also { clave = it } }
        override fun borrar() { clave = null }
    }

    private val ctx: Application get() = ApplicationProvider.getApplicationContext()
    private val base get() = ctx.getDatabasePath(ClaveDb.BASE).apply { parentFile!!.mkdirs() }
    private val clave get() = File(ctx.noBackupFilesDir, "db.key").apply { parentFile!!.mkdirs() }
    private val m = Falsa()

    @Test fun laPrimeraVezSeCreaYLuegoEsLaMisma() {
        val a = ClaveDb.obtener(ctx, m)
        base.writeText("datos")
        assertArrayEquals(a, ClaveDb.obtener(ctx, m))
        assertEquals(1, m.creadas)
        assertTrue(ClaveDb.sePuedeAbrir(ctx, m))
    }

    /** Un fallo pasajero de Android no debe pisar la clave buena: al reiniciar, los datos siguen ahí. */
    @Test fun siAndroidNoRespondeNoSeCreaOtraClave() {
        val a = ClaveDb.obtener(ctx, m)
        base.writeText("datos")
        m.responde = false
        assertFalse(ClaveDb.sePuedeAbrir(ctx, m))
        assertEquals(1, m.creadas)
        m.responde = true
        assertArrayEquals(a, ClaveDb.obtener(ctx, m))
    }

    @Test fun conDatosPeroSinClaveNoSeCreaOtra() {
        base.writeText("datos")
        assertFalse(ClaveDb.sePuedeAbrir(ctx, m))
        assertEquals(0, m.creadas)
        assertFalse(clave.exists())
    }

    @Test fun empezarDeCeroApartaLosDatosSinBorrarlos() {
        ClaveDb.obtener(ctx, m)
        base.writeText("datos"); File(base.path + "-wal").writeText("diario")
        m.clave = null
        assertFalse(ClaveDb.sePuedeAbrir(ctx, m))
        assertTrue(ClaveDb.empezarDeCero(ctx, 1_234, m))
        assertFalse(base.exists())
        val apartados = File(ctx.noBackupFilesDir, "apartados_1234")
        assertEquals(setOf("db.key", "kilotrazo.db", "kilotrazo.db-wal"), apartados.list()!!.toSet())
        assertEquals("datos", File(apartados, "kilotrazo.db").readText())
        assertTrue(ClaveDb.sePuedeAbrir(ctx, m))
    }

    /** La clave de Android existe pero está dañada: sin borrarla no habría forma de salir de esa pantalla. */
    @Test fun empezarDeCeroTambienConLaClaveDeAndroidDanada() {
        ClaveDb.obtener(ctx, m)
        base.writeText("datos")
        m.clave = SecretKeySpec(ByteArray(5), "AES") // cifrar con ella falla siempre
        assertFalse(ClaveDb.sePuedeAbrir(ctx, m))
        assertTrue(ClaveDb.empezarDeCero(ctx, 1_234, m))
        assertTrue(ClaveDb.sePuedeAbrir(ctx, m))
    }

    /** Si la clave de Android sirve, no se borra: con ella aún se podrían leer los datos apartados. */
    @Test fun siLaClaveDeAndroidSirveSeConserva() {
        ClaveDb.obtener(ctx, m)
        base.writeText("datos"); clave.delete()
        assertTrue(ClaveDb.empezarDeCero(ctx, 1_234, m))
        assertEquals(1, m.creadas)
    }
}
