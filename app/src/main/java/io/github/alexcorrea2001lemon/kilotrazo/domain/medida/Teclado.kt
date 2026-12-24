package io.github.alexcorrea2001lemon.kilotrazo.domain.medida

import java.math.BigDecimal

/** El valor mientras se escribe y dónde está el cursor (0 = delante de todo). */
data class EdicionValor(val texto: String, val cursor: Int)

/** «1102,31» (libras) es lo más largo que hace falta. */
private const val LARGO_MAXIMO = 7

/**
 * Aplica una tecla en la posición del [cursor]: cifras, «,» y «⌫». Si no cabe (otra coma, un tercer decimal…), no cambia nada.
 * Adaptado del teclado de Sycee.
 */
fun teclear(texto: String, cursor: Int, tecla: String): EdicionValor {
    val c = cursor.coerceIn(0, texto.length)
    val sinCambio = EdicionValor(texto, c)
    fun poner(trozo: String): EdicionValor {
        val nuevo = texto.substring(0, c) + trozo + texto.substring(c)
        return if (nuevo.length > LARGO_MAXIMO) sinCambio else EdicionValor(nuevo, c + trozo.length)
    }
    val coma = texto.indexOf(',')
    return when {
        tecla == "⌫" -> if (c == 0) sinCambio else EdicionValor(texto.removeRange(c - 1, c), c - 1)
        tecla == "," -> if (coma >= 0 || texto.length - c > 2) sinCambio else poner(if (c == 0) "0," else ",")
        tecla.length != 1 || tecla[0] !in '0'..'9' -> sinCambio
        coma in 0 until c && texto.length - coma - 1 >= 2 -> sinCambio
        else -> poner(tecla)
    }
}

/** Botones + y −: suma o resta décimas a lo escrito, sin bajar de cero. */
fun ajustarDecima(texto: String, pasos: Int): String {
    val actual = texto.removeSuffix(",").replace(',', '.').toBigDecimalOrNull() ?: BigDecimal.ZERO
    val nuevo = (actual + BigDecimal(pasos).movePointLeft(1)).max(BigDecimal.ZERO)
    return nuevo.setScale(maxOf(1, actual.scale())).toPlainString().replace('.', ',')
}
