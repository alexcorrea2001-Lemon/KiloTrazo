package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.imcMilesimas
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.LIMITES_ALTURA
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.LIMITES_PESO
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud.CM
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud.IN
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearAltura
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearDiferenciaImc
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearImc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImcTest {
    @Test fun pesoEntreAlturaAlCuadrado() {
        assertEquals(24_744, imcMilesimas(78_400, 17_800)) // 78,4 / 1,78²
        assertEquals(25_000, imcMilesimas(100_000, 20_000))
    }

    @Test fun losExtremosNoSeDesbordan() {
        for (g in listOf(LIMITES_PESO.first, LIMITES_PESO.last)) for (a in listOf(LIMITES_ALTURA.first, LIMITES_ALTURA.last)) assertTrue(imcMilesimas(g, a) > 0)
        assertEquals(2_000_000, imcMilesimas(500_000, 5_000))
    }

    @Test fun seMuestraConUnDecimal() {
        assertEquals("24,7", formatearImc(24_745))
        assertEquals("24,8", formatearImc(24_750))
        assertEquals("25,0", formatearImc(25_000))
        assertEquals("−0,3", formatearDiferenciaImc(-253))
        assertEquals("0,0", formatearDiferenciaImc(-40))
    }

    @Test fun alturaEnMetrosOEnPies() {
        assertEquals("1,78 m", formatearAltura(17_800, CM))
        assertEquals("2,00 m", formatearAltura(20_000, CM))
        assertEquals("5′ 10″", formatearAltura(17_800, IN))
        assertEquals("6′ 0″", formatearAltura(18_288, IN))
        assertEquals("sin 12 pulgadas", "6′ 0″", formatearAltura(18_200, IN))
    }
}
