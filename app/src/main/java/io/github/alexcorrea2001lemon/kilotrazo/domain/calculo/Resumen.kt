package io.github.alexcorrea2001lemon.kilotrazo.domain.calculo

import java.time.LocalDate

/** [cambio]: último menos primero; null con un solo registro. */
data class ResumenPeriodo(val media: Media, val minimo: Punto, val maximo: Punto, val cambio: Int?, val n: Int) {
    /** Dónde cae la media entre el más bajo (0) y el más alto (1); null si son iguales. */
    val sitioMedia: Float? get() = (maximo.valor - minimo.valor).takeIf { it > 0 }?.let { (media.valor - minimo.valor).toFloat() / it }
}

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

/** De dónde a dónde va una época en su barra, y dónde cae su media, de 0 a 1. */
data class Tira(val desde: Float, val media: Float, val hasta: Float)

private const val MARGEN = 0.1f

/** Las dos épocas que se comparan, con la misma escala y un poco de aire a los lados. */
fun tiras(a: ResumenPeriodo, b: ResumenPeriodo): Pair<Tira, Tira> {
    val desde = minOf(a.minimo.valor, b.minimo.valor)
    val ancho = maxOf(a.maximo.valor, b.maximo.valor) - desde
    val aire = (ancho * MARGEN).coerceAtLeast(1f)
    fun sitio(v: Int) = (v - desde + aire) / (ancho + aire * 2)
    fun tira(r: ResumenPeriodo) = Tira(sitio(r.minimo.valor), sitio(r.media.valor), sitio(r.maximo.valor))
    return tira(a) to tira(b)
}
