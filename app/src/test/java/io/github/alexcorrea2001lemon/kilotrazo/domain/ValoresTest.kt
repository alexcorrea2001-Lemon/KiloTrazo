package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud.CM
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud.IN
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso.KG
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso.LB
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.centesimasLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.centesimasPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.esCambioRaro
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearDiferenciaLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearDiferenciaPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.leerLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.leerPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.textoCentesimas
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.textoPorcentaje
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.textosEje
import io.github.alexcorrea2001lemon.kilotrazo.domain.texto.claveTexto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValoresTest {
    @Test fun leeConComaConPuntoYSinDecimales() {
        assertEquals(78_400, leerPeso("78,4", KG).getOrThrow())
        assertEquals(78_450, leerPeso("78.45", KG).getOrThrow())
        assertEquals(78_000, leerPeso("78", KG).getOrThrow())
        assertEquals(78_400, leerPeso(" 78,4 ", KG).getOrThrow())
    }

    @Test fun laComaFinalNoMolesta() = assertEquals(78_000, leerPeso("78,", KG).getOrThrow())

    @Test fun leeOtrasUnidades() {
        assertEquals(78_381, leerPeso("172,8", LB).getOrThrow())
        assertEquals(8_400, leerLongitud("84", CM).getOrThrow())
        assertEquals(8_407, leerLongitud("33,1", IN).getOrThrow())
    }

    @Test fun formateaConUnaODosDecimales() {
        assertEquals("78,4 kg", formatearPeso(78_400, KG))
        assertEquals("80,0 kg", formatearPeso(80_000, KG))
        assertEquals("78,45", formatearPeso(78_450, KG, conUnidad = false))
        assertEquals("78,05 kg", formatearPeso(78_050, KG))
        assertEquals("172,84 lb", formatearPeso(78_400, LB))
        assertEquals("101,5 cm", formatearLongitud(10_150, CM))
    }

    @Test fun lasDiferenciasLlevanSigno() {
        assertEquals("−0,3 kg", formatearDiferenciaPeso(-300, KG))
        assertEquals("+0,3 kg", formatearDiferenciaPeso(300, KG))
        assertEquals("0,0 kg", formatearDiferenciaPeso(0, KG))
        assertEquals("−1,5 cm", formatearDiferenciaLongitud(-150, CM))
    }

    @Test fun unaDiferenciaQueSeRedondeaACeroNoLlevaSigno() = assertEquals("0,0 kg", formatearDiferenciaPeso(-4, KG))

    @Test fun enLibrasIdaYVueltaNoCambiaElValor() {
        for (c in 500..110_000) {
            val g = leerPeso("${c / 100},${(c % 100).toString().padStart(2, '0')}", LB).getOrThrow()
            assertEquals(g, leerPeso(formatearPeso(g, LB, conUnidad = false), LB).getOrThrow())
        }
    }

    @Test fun enPulgadasIdaYVueltaNoCambiaElValor() {
        for (c in 40..11_800) {
            val d = leerLongitud("${c / 100},${(c % 100).toString().padStart(2, '0')}", IN).getOrThrow()
            assertEquals(d, leerLongitud(formatearLongitud(d, IN, conUnidad = false), IN).getOrThrow())
        }
    }

    @Test fun limitesDelPeso() {
        assertTrue(leerPeso("1,99", KG).isFailure)
        assertTrue(leerPeso("2", KG).isSuccess)
        assertTrue(leerPeso("500", KG).isSuccess)
        assertTrue(leerPeso("500,01", KG).isFailure)
        assertTrue(leerPeso("99999999999", KG).isFailure)
    }

    @Test fun limitesDeLasMedidas() {
        assertTrue(leerLongitud("0,9", CM).isFailure)
        assertTrue(leerLongitud("1", CM).isSuccess)
        assertTrue(leerLongitud("300", CM).isSuccess)
        assertTrue(leerLongitud("300,1", CM).isFailure)
    }

    @Test fun loQueNoEsUnNumeroNoVale() {
        listOf("", ",", "abc", "7,8,4", "-5", "1e2", "٧٨").forEach { assertTrue("«$it»", leerPeso(it, KG).isFailure) }
    }

    @Test fun losMotivosSeEntienden() {
        assertEquals("Escribe un valor", leerPeso("", KG).exceptionOrNull()!!.message)
        assertEquals("Usa como mucho dos decimales", leerPeso("78,456", KG).exceptionOrNull()!!.message)
        assertEquals("El peso debe estar entre 2 y 500 kg", leerPeso("900", KG).exceptionOrNull()!!.message)
        assertEquals("El peso debe estar entre 4,41 y 1102,31 lb", leerPeso("2000", LB).exceptionOrNull()!!.message)
        assertEquals("La medida debe estar entre 1 y 300 cm", leerLongitud("999", CM).exceptionOrNull()!!.message)
    }

    @Test fun losLimitesQueDiceElMensajeSonValidos() {
        assertTrue(leerPeso("4,41", LB).isSuccess)
        assertTrue(leerPeso("1102,31", LB).isSuccess)
    }

    @Test fun masDeUnDiezPorCientoEsRaro() {
        assertFalse(esCambioRaro(88_000, 80_000))
        assertTrue(esCambioRaro(88_100, 80_000))
        assertTrue(esCambioRaro(71_900, 80_000))
        assertFalse(esCambioRaro(8_050, null))
    }

    @Test fun claveSinTildesNiEspaciosSobrantes() {
        assertEquals("medico", claveTexto("  MÉDICO "))
        assertEquals(claveTexto("Brazo izquierdo"), claveTexto("brazo   izquierdo"))
    }

    @Test fun lasMediasSeMuestranConUnDecimal() {
        assertEquals("78,6 kg", formatearPeso(78_550, KG, unDecimal = true))
        assertEquals("80,0 kg", formatearPeso(80_000, KG, unDecimal = true))
        assertEquals("78,55 kg", formatearPeso(78_550, KG))
        assertEquals("84,3 cm", formatearLongitud(8_425, CM, unDecimal = true))
        assertEquals("−0,4 kg", formatearDiferenciaPeso(-350, KG, unDecimal = true))
        assertEquals("sin signo si se queda en cero", "0,0 kg", formatearDiferenciaPeso(-40, KG, unDecimal = true))
        assertEquals("+0,1 cm", formatearDiferenciaLongitud(5, CM, unDecimal = true))
    }

    @Test fun porcentajes() {
        assertEquals("−0,8 %", textoPorcentaje(-8))
        assertEquals("+3,2 %", textoPorcentaje(32))
        assertEquals("−12,0 %", textoPorcentaje(-120))
        assertEquals("0,0 %", textoPorcentaje(0))
    }

    @Test fun centesimasParaElEje() {
        assertEquals(7_840L, centesimasPeso(78_400, KG))
        assertEquals(17_284L, centesimasPeso(78_400, LB))
        assertEquals(8_450L, centesimasLongitud(8_450, CM))
        assertEquals(3_327L, centesimasLongitud(8_450, IN))
        assertEquals("78,5", textoCentesimas(7_850))
        assertEquals("78,25", textoCentesimas(7_825))
        assertEquals("80,0", textoCentesimas(8_000))
    }

    @Test fun elEjeSoloLlevaDecimalesSiHacenFalta() {
        assertEquals(listOf("72", "73", "100"), textosEje(listOf(7_200, 7_300, 10_000)))
        assertEquals(listOf("72,0", "72,5"), textosEje(listOf(7_200, 7_250)))
    }
}
