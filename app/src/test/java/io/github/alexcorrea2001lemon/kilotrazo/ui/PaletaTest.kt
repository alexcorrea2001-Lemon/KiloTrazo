package io.github.alexcorrea2001lemon.kilotrazo.ui

import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Acento
import androidx.compose.ui.graphics.luminance
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.sobre
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletaTest {
    @Test fun elColorInicialEsElCoralDeLosIconos() {
        assertEquals(Acento.CORAL, Acento.POR_DEFECTO)
        assertEquals(0xFFFD6365, Acento.CORAL.argb)
        assertEquals(12, Acento.entries.size)
    }

    @Test fun elTextoSeLeeSobreTodosLosColores() = Acento.entries.forEach { a ->
        val (x, y) = listOf(a.color.luminance(), sobre(a.color).luminance()).sorted()
        val contraste = (y + 0.05f) / (x + 0.05f)
        assertTrue("${a.nombre}: $contraste", contraste >= 4.5f)
    }
}
