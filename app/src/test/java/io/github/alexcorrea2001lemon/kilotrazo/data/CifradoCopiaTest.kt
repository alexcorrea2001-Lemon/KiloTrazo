package io.github.alexcorrea2001lemon.kilotrazo.data

import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CifradoCopia
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaInvalida
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class CifradoCopiaTest {
    private val datos = "datos inventados".toByteArray()

    @Test fun idaYVuelta() {
        val c = CifradoCopia.cifrar(datos, "clave larga")
        assertTrue(CifradoCopia.estaCifrada(c)); assertFalse(CifradoCopia.estaCifrada(datos))
        assertArrayEquals(datos, CifradoCopia.descifrar(c, "clave larga"))
    }

    @Test fun dosCopiasIgualesNoSeParecen() = assertFalse(CifradoCopia.cifrar(datos, "x").contentEquals(CifradoCopia.cifrar(datos, "x")))

    @Test fun conOtraClaveTocadaOCortadaNoSeAbre() {
        val c = CifradoCopia.cifrar(datos, "clave")
        assertThrows(CopiaInvalida::class.java) { CifradoCopia.descifrar(c, "otra") }
        assertThrows(CopiaInvalida::class.java) { CifradoCopia.descifrar(c.copyOf().also { it[it.size - 1] = (it[it.size - 1] + 1).toByte() }, "clave") }
        assertThrows(CopiaInvalida::class.java) { CifradoCopia.descifrar(c.copyOf(30), "clave") }
    }
}
