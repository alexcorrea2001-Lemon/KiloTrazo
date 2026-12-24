package io.github.alexcorrea2001lemon.kilotrazo.domain.medida

import java.math.BigDecimal

/** «1102,31» (libras) es lo más largo que hace falta. */
private const val LARGO_MAXIMO = 7

/** Solo lo que puede formar parte de un valor. El teclado del móvil puede dar punto en vez de coma. */
fun limpiarValor(texto: String): String = texto.filter { it in '0'..'9' || it == ',' || it == '.' }.replace('.', ',').take(LARGO_MAXIMO)

/** Botones + y −: suma o resta décimas a lo escrito, sin bajar de cero. */
fun ajustarDecima(texto: String, pasos: Int): String {
    val actual = decimasDe(texto) ?: BigDecimal.ZERO
    val nuevo = (actual + BigDecimal(pasos)).max(BigDecimal.ZERO).movePointLeft(1)
    return nuevo.setScale(maxOf(1, nuevo.stripTrailingZeros().scale())).toPlainString().replace('.', ',')
}

/** «78,45» → 784,5 décimas; null si no es un número. */
fun decimasDe(texto: String): BigDecimal? = texto.removeSuffix(",").replace(',', '.').toBigDecimalOrNull()?.movePointRight(1)

/** 784 → «78,4» */
fun textoDecimas(decimas: Int): String = "${decimas / 10},${decimas % 10}"
