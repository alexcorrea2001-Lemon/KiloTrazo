package io.github.alexcorrea2001lemon.kilotrazo.domain.calculo

import java.time.temporal.ChronoUnit

/** Un tramo de curva que llega a ([x], [y]), con sus dos puntos de control. */
data class Arco(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val x: Float, val y: Float)

/**
 * Una curva suave por todos los [puntos], en orden. Entre dos puntos nunca sube por encima del más alto ni baja del más bajo
 * (es cúbica y monótona): la línea no enseña un valor que no se haya apuntado.
 */
fun curva(puntos: List<Pair<Float, Float>>): List<Arco> {
    if (puntos.size < 2) return emptyList()
    val pendientes = puntos.zipWithNext { (x0, y0), (x1, y1) -> if (x1 > x0) (y1 - y0) / (x1 - x0) else 0f }
    val tangentes = puntos.indices.map { i ->
        val antes = pendientes.getOrNull(i - 1) ?: return@map pendientes[i]
        val despues = pendientes.getOrNull(i) ?: return@map antes
        // La media armónica: cero en los picos y nunca más del doble de la menos inclinada.
        if (antes * despues <= 0f) 0f else 2 * antes * despues / (antes + despues)
    }
    return puntos.zipWithNext().mapIndexed { i, (a, b) ->
        val tercio = (b.first - a.first) / 3
        Arco(a.first + tercio, a.second + tangentes[i] * tercio, b.first - tercio, b.second - tangentes[i + 1] * tercio, b.first, b.second)
    }
}

private const val DIAS_HUECO = 14
private const val VECES_LO_NORMAL = 3

/**
 * A partir de cuántos días sin nada hay un hueco: dos semanas, o tres veces lo que se suele tardar en volver a pesarse.
 * Quien se pesa una vez al mes no tiene un hueco cada mes.
 */
fun diasDeHueco(tramos: List<Tramo>): Int {
    val esperas = tramos.zipWithNext { a, b -> ChronoUnit.DAYS.between(a.hasta, b.desde).toInt() }.sorted()
    return maxOf(DIAS_HUECO, (esperas.getOrNull(esperas.size / 2) ?: 0) * VECES_LO_NORMAL)
}
