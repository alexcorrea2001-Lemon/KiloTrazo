package io.github.alexcorrea2001lemon.kilotrazo.ui

import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.pendientes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurvaTest {
    /** Entre dos registros la línea no puede subir más ni bajar más que ellos: parecería un peso que nunca hubo. */
    @Test fun noSePasaNiPorArribaNiPorAbajo() {
        val azar = java.util.Random(7)
        repeat(300) {
            val xs = generateSequence(0f) { x -> x + 1 + azar.nextInt(60) }.take(12).toList()
            val ys = xs.map { azar.nextInt(200).toFloat() }
            val m = pendientes(xs, ys)
            for (i in 0 until xs.lastIndex) {
                val h = xs[i + 1] - xs[i]
                val abajo = minOf(ys[i], ys[i + 1]) - 0.01f
                val arriba = maxOf(ys[i], ys[i + 1]) + 0.01f
                for (k in 0..20) {
                    val t = k / 20f
                    val y = (2 * t * t * t - 3 * t * t + 1) * ys[i] + (t * t * t - 2 * t * t + t) * h * m[i] + (-2 * t * t * t + 3 * t * t) * ys[i + 1] + (t * t * t - t * t) * h * m[i + 1]
                    assertTrue("$y fuera de $abajo..$arriba", y in abajo..arriba)
                }
            }
        }
    }

    @Test fun conUnoDosOIgualesNoFalla() {
        assertEquals(listOf(0f), pendientes(listOf(5f), listOf(1f)))
        assertEquals(listOf(2f, 2f), pendientes(listOf(0f, 1f), listOf(0f, 2f)))
        assertEquals(listOf(0f, 0f, 0f), pendientes(listOf(0f, 1f, 2f), listOf(3f, 3f, 3f)))
    }
}
