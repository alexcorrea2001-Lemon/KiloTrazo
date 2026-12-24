package io.github.alexcorrea2001lemon.kilotrazo.domain.calculo

import java.time.LocalDate

/** [cambio]: último menos primero; null con un solo registro. */
data class ResumenPeriodo(val media: Media, val minimo: Punto, val maximo: Punto, val cambio: Int?, val n: Int)

/** null si no hay registros en el rango. Si el mínimo o el máximo se repite, se da el más reciente. */
fun resumir(puntos: List<Punto>, r: ClosedRange<LocalDate>): ResumenPeriodo? {
    val dentro = puntos.filter { it.fecha in r }.sortedByDescending { it.fecha }
    if (dentro.isEmpty()) return null
    return ResumenPeriodo(
        media = media(dentro)!!,
        minimo = dentro.minBy { it.valor },
        maximo = dentro.maxBy { it.valor },
        cambio = if (dentro.size > 1) dentro.first().valor - dentro.last().valor else null,
        n = dentro.size,
    )
}

/** [porMil]: tanto por mil respecto al primero (−8 = −0,8 %). */
data class DesdeInicio(val primero: Punto, val ultimo: Punto, val diferencia: Int, val porMil: Int)

/** null con menos de dos registros. */
fun desdeInicio(puntos: List<Punto>): DesdeInicio? {
    if (puntos.size < 2) return null
    val a = puntos.minBy { it.fecha }
    val b = puntos.maxBy { it.fecha }
    val dif = b.valor - a.valor
    return DesdeInicio(a, b, dif, dividir(dif * 1_000L, a.valor.toLong()).toInt())
}

/** Solo si hay registro ayer y hoy. */
fun respectoAyer(puntos: List<Punto>, hoy: LocalDate): Int? {
    val h = puntos.firstOrNull { it.fecha == hoy } ?: return null
    val a = puntos.firstOrNull { it.fecha == hoy.minusDays(1) } ?: return null
    return h.valor - a.valor
}
