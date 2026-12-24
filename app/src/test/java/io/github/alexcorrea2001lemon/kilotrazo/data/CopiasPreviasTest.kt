package io.github.alexcorrea2001lemon.kilotrazo.data

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaInvalida
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiasPrevias
import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class CopiasPreviasTest {
    private val ctx: Application get() = ApplicationProvider.getApplicationContext()
    private val previas get() = CopiasPrevias(ctx) { ByteArray(32) { 7 } }
    private val datos = "peso 78,4 de prueba".toByteArray()
    private val carpeta get() = File(ctx.filesDir, "copias").apply { mkdirs() }

    @Test fun enElArchivoNoSeLeeNada() {
        previas.guardar("restaurar", 1_000, datos)
        val p = previas.listar().single()
        assertEquals(listOf("restaurar", 1_000L), listOf(p.motivo, p.fecha))
        assertFalse(p.archivo.readText(Charsets.ISO_8859_1).contains("78,4"))
        assertArrayEquals(datos, previas.leer(p))
    }

    @Test fun lasAntiguasSinCifrarSeLeenYSeCifran() {
        val vieja = File(carpeta, "antes_de_actualizar_500.kilotrazo").apply { writeBytes(datos); setLastModified(1_000_000) }
        assertArrayEquals(datos, previas.leer(previas.listar().single()))
        previas.cifrarAntiguas()
        previas.cifrarAntiguas()
        assertFalse(vieja.readText(Charsets.ISO_8859_1).contains("78,4"))
        assertArrayEquals(datos, previas.leer(previas.listar().single()))
        assertEquals("conserva su antigüedad", 1_000_000L, vieja.lastModified())
    }

    @Test fun conOtraClaveOManipuladaNoSeAbre() {
        previas.guardar("restaurar", 1_000, datos)
        val p = previas.listar().single()
        assertThrows(CopiaInvalida::class.java) { CopiasPrevias(ctx) { ByteArray(32) { 8 } }.leer(p) }
        p.archivo.writeBytes(p.archivo.readBytes().also { it[it.size - 1] = (it.last() + 1).toByte() })
        assertThrows(CopiaInvalida::class.java) { previas.leer(p) }
    }

    /** Cancelar una actualización varias veces no debe llevarse la copia de antes de restaurar. */
    @Test fun lasDeActualizarNoDesplazanALasDeRestaurar() {
        previas.guardar("restaurar", 1, datos)
        (2L..6L).forEach { previas.guardar("actualizar", it, datos) }
        assertEquals(listOf("actualizar" to 6L, "restaurar" to 1L), previas.listar().map { it.motivo to it.fecha })
    }

    @Test fun soloSeGuardanLasTresUltimas() {
        (1L..5L).forEach { previas.guardar("restaurar", it, datos); File(carpeta, "antes_de_restaurar_$it.kilotrazo").setLastModified(it * 10_000) }
        assertEquals(listOf(5L, 4L, 3L), previas.listar().map { it.fecha })
    }
}
