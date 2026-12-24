package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.eje
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Todo en centésimas de la unidad elegida: 7840 = 78,4 kg. */
class EjeTest {
    @Test fun noParteDeCero() = assertEquals(listOf(7750L, 7800, 7850, 7900, 7950, 8000), eje(7840, 7870, 200))

    @Test fun losValoresIgualesTambienTienenEje() = assertEquals(listOf(7700L, 7750, 7800, 7850, 7900, 7950), eje(7840, 7840, 200))

    @Test fun rangoAmplio() = assertEquals(listOf(6000L, 7000, 8000, 9000, 10000), eje(6500, 9120, 200))

    @Test fun losDatosSiempreCaben() {
        for (a in 100L..50_000 step 137) for (b in longArrayOf(0, 3, 90, 2_000)) for (amplitud in longArrayOf(79, 200, 441)) {
            val e = eje(a, a + b, amplitud)
            assertTrue("$a +$b: $e", e.first() <= a && e.last() >= a + b && e.size in 3..8 && e.last() - e.first() >= amplitud)
        }
    }
}
