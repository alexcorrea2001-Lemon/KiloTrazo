package io.github.alexcorrea2001lemon.kilotrazo.ui.graficos

import kotlin.math.sqrt

/**
 * Pendientes de una curva suave que pasa por todos los puntos sin pasarse por arriba ni por abajo entre dos registros
 * (cúbica monótona de Fritsch y Carlson). [xs] va en orden creciente.
 */
internal fun pendientes(xs: List<Float>, ys: List<Float>): List<Float> {
    val n = xs.size
    if (n < 2) return List(n) { 0f }
    val s = List(n - 1) { (ys[it + 1] - ys[it]) / (xs[it + 1] - xs[it]) }
    val m = MutableList(n) { i -> when (i) { 0 -> s.first(); n - 1 -> s.last(); else -> if (s[i - 1] * s[i] <= 0f) 0f else (s[i - 1] + s[i]) / 2 } }
    s.forEachIndexed { i, k ->
        if (k == 0f) { m[i] = 0f; m[i + 1] = 0f } else {
            val a = m[i] / k
            val b = m[i + 1] / k
            val r = a * a + b * b
            if (r > 9f) { val t = 3f / sqrt(r); m[i] = t * a * k; m[i + 1] = t * b * k }
        }
    }
    return m
}
