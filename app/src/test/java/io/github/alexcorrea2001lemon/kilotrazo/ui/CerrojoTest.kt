package io.github.alexcorrea2001lemon.kilotrazo.ui

import io.github.alexcorrea2001lemon.kilotrazo.ui.bloqueo.Cerrojo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CerrojoTest {
    @Test fun seBloqueaSegunElTiempoFuera() {
        assertTrue(Cerrojo.debeBloquear(1_000, 61_000, 60_000))
        assertFalse(Cerrojo.debeBloquear(1_000, 60_999, 60_000))
        assertTrue("al instante", Cerrojo.debeBloquear(1_000, 1_000, 0))
    }
    @Test fun sinHaberSalidoNoSeBloquea() = assertFalse(Cerrojo.debeBloquear(0, 99_999, 0))
}
