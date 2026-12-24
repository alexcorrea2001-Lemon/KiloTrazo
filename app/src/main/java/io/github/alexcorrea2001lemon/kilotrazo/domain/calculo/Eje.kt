package io.github.alexcorrea2001lemon.kilotrazo.domain.calculo

/**
 * Marcas del eje vertical, en centésimas de la unidad: pasos redondos (1, 2 o 5 × 10ⁿ) que abarcan los datos.
 * No parte de cero, y nunca mide menos que [amplitudMinima]: así una décima no parece un gran cambio.
 */
fun eje(minimo: Long, maximo: Long, amplitudMinima: Long, tramos: Int = 4): List<Long> {
    var a = minimo
    var b = maximo
    if (b - a < amplitudMinima) {
        a = (minimo + maximo - amplitudMinima) / 2
        b = a + amplitudMinima
    }
    val paso = generateSequence(1L) { it * 10 }.flatMap { sequenceOf(it, it * 2, it * 5) }.first { it * tramos >= b - a }
    val desde = Math.floorDiv(a, paso) * paso
    val hasta = -Math.floorDiv(-b, paso) * paso
    return (desde..hasta step paso).toList()
}
