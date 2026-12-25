package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Tramo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.curva
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.diasDeHueco
import java.time.LocalDate
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurvaTest {
    @Test fun pasaPorTodosLosPesos() {
        val p = listOf(0f to 10f, 1f to 4f, 3f to 6f, 4f to 6f)
        assertEquals(p.drop(1), curva(p).map { it.x to it.y })
    }

    /** Con los puntos de control entre los dos pesos, la curva no puede enseñar un peso que no hubo. */
    @Test fun nuncaSeSaleDeLosPesosDeAlLado() {
        val azar = Random(7)
        repeat(2_000) {
            var x = 0f
            val p = List(azar.nextInt(2, 20)) { x += azar.nextFloat() * 50; x to azar.nextFloat() * 300 }
            curva(p).forEachIndexed { i, a ->
                val (y0, y1) = listOf(p[i].second, p[i + 1].second).sorted()
                assertTrue("$p", a.y1 in y0 - 0.01f..y1 + 0.01f && a.y2 in y0 - 0.01f..y1 + 0.01f && a.x1 in p[i].first..a.x && a.x2 in p[i].first..a.x)
            }
        }
    }

    @Test fun conUnPuntoOConDosEnElMismoSitioNoFalla() {
        assertTrue(curva(emptyList()).isEmpty()); assertTrue(curva(listOf(1f to 1f)).isEmpty())
        assertTrue(curva(listOf(1f to 1f, 1f to 5f, 2f to 5f)).all { it.y1.isFinite() && it.y2.isFinite() })
    }

    private fun tramos(vararg dias: Long) = dias.map { d -> LocalDate.of(2030, 1, 1).plusDays(d).let { Tramo(it, it, 78_000, 1) } }

    @Test fun elHuecoDependeDeCadaCuantoSePesaUno() {
        assertEquals("cada día o casi", 14, diasDeHueco(tramos(0, 1, 2, 4, 30)))
        assertEquals("una vez al mes", 84, diasDeHueco(tramos(0, 28, 56, 84, 200)))
        assertEquals(14, diasDeHueco(emptyList())); assertEquals(14, diasDeHueco(tramos(3)))
    }
}
