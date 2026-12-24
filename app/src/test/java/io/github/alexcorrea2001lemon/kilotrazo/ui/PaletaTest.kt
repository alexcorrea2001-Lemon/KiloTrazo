package io.github.alexcorrea2001lemon.kilotrazo.ui

import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Acento
import org.junit.Assert.assertEquals
import org.junit.Test

class PaletaTest {
    @Test fun elColorInicialEsElCoralDeLosIconos() {
        assertEquals(Acento.CORAL, Acento.POR_DEFECTO)
        assertEquals(0xFFFD6365, Acento.CORAL.argb)
        assertEquals(12, Acento.entries.size)
    }
}
