package io.github.alexcorrea2001lemon.kilotrazo.domain.medida

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

class ValorInvalido(val motivo: String) : IllegalArgumentException(motivo)

/** Gramos: de 2 a 500 kg. */
val LIMITES_PESO = 2_000..500_000

/** Décimas de milímetro: de 1 a 300 cm. */
val LIMITES_LONGITUD = 100..30_000

/** Décimas de milímetro: de 50 a 250 cm. */
val LIMITES_ALTURA = 5_000..25_000

private const val MENOS = '−'
private val NUMERO = Regex("[0-9]+(?:[.,]([0-9]*))?")

/** «78,4» → 78400 g. Admite coma o punto y hasta dos decimales. */
fun leerPeso(texto: String, u: UnidadPeso): Result<Int> = leer(texto, u.gramos, u.simbolo, LIMITES_PESO, "El peso")

/** «84,5» → 8450 décimas de milímetro. */
fun leerLongitud(texto: String, u: UnidadLongitud): Result<Int> = leer(texto, u.decimasMm, u.simbolo, LIMITES_LONGITUD, "La medida")

/** [unDecimal]: para las medias, que no necesitan más. */
fun formatearPeso(gramos: Int, u: UnidadPeso, conUnidad: Boolean = true, unDecimal: Boolean = false): String =
    formatear(gramos, u.gramos, u.simbolo, conUnidad, unDecimal)

fun formatearLongitud(decimasMm: Int, u: UnidadLongitud, conUnidad: Boolean = true, unDecimal: Boolean = false): String =
    formatear(decimasMm, u.decimasMm, u.simbolo, conUnidad, unDecimal)

fun formatearDiferenciaPeso(gramos: Int, u: UnidadPeso, unDecimal: Boolean = false): String = conSigno(gramos, u.gramos, u.simbolo, unDecimal)

fun formatearDiferenciaLongitud(decimasMm: Int, u: UnidadLongitud, unDecimal: Boolean = false): String =
    conSigno(decimasMm, u.decimasMm, u.simbolo, unDecimal)

/** Centésimas de la unidad elegida: 78 400 g → 7840. Para dibujar los ejes en números redondos de esa unidad. */
fun centesimasPeso(gramos: Int, u: UnidadPeso): Long = redondear(gramos, u.gramos, 2).unscaledValue().toLong()

fun centesimasLongitud(decimasMm: Int, u: UnidadLongitud): Long = redondear(decimasMm, u.decimasMm, 2).unscaledValue().toLong()

/** 7850 → «78,5» */
fun textoCentesimas(c: Long): String = texto(BigDecimal.valueOf(c, 2))

/** Las cifras del eje de una gráfica: «72» y «73», o «72,0» y «72,5» si alguna lleva decimales. */
fun textosEje(marcas: List<Long>): List<String> = if (marcas.all { it % 100 == 0L }) marcas.map { "${it / 100}" } else marcas.map(::textoCentesimas)

/** −8 → «−0,8 %» */
fun textoPorcentaje(porMil: Int): String = signo(porMil) + texto(BigDecimal.valueOf(abs(porMil.toLong()), 1)) + " %"

/** 24 745 → «24,7» */
fun formatearImc(milesimas: Int): String = texto(redondear(milesimas, MIL, 1))

fun formatearDiferenciaImc(milesimas: Int): String = redondear(milesimas, MIL, 1).let { signo(it.signum()) + texto(it.abs()) }

private val MIL = BigDecimal(1_000)
private const val PULGADAS_POR_PIE = 12

/** Pulgadas enteras: nadie dice su altura con decimales de pulgada. */
fun pulgadas(decimasMm: Int): Int = redondear(decimasMm, UnidadLongitud.IN.decimasMm, 0).toInt()

/** «1,78 m» o «5′ 10″» */
fun formatearAltura(decimasMm: Int, u: UnidadLongitud): String = when (u) {
    UnidadLongitud.CM -> redondear(decimasMm, BigDecimal(10_000), 2).toPlainString().replace('.', ',') + " m"
    UnidadLongitud.IN -> pulgadas(decimasMm).let { "${it / PULGADAS_POR_PIE}′ ${it % PULGADAS_POR_PIE}″" }
}

/** Más de un 10 % respecto al registro más cercano: suele ser una errata, así que se pregunta antes de guardar. */
fun esCambioRaro(nuevo: Int, cercano: Int?): Boolean = cercano != null && abs(nuevo - cercano) * 10L > cercano

private fun leer(texto: String, porUnidad: BigDecimal, simbolo: String, limites: IntRange, que: String): Result<Int> = runCatching {
    val t = texto.trim()
    if (t.isEmpty()) throw ValorInvalido("Escribe un valor")
    val partes = NUMERO.matchEntire(t) ?: throw ValorInvalido("Escribe solo números")
    if (partes.groupValues[1].length > 2) throw ValorInvalido("Usa como mucho dos decimales")
    val valor = (BigDecimal(t.replace(',', '.').removeSuffix(".")) * porUnidad).setScale(0, RoundingMode.HALF_UP)
    if (valor < BigDecimal(limites.first) || valor > BigDecimal(limites.last)) {
        // Los límites se redondean hacia dentro: lo que dice el mensaje siempre se puede escribir.
        val min = limite(limites.first, porUnidad, RoundingMode.CEILING)
        val max = limite(limites.last, porUnidad, RoundingMode.FLOOR)
        throw ValorInvalido("$que debe estar entre $min y $max $simbolo")
    }
    valor.toInt()
}

private fun limite(v: Int, porUnidad: BigDecimal, hacia: RoundingMode): String =
    BigDecimal(v).divide(porUnidad, 2, hacia).stripTrailingZeros().toPlainString().replace('.', ',')

private fun redondear(v: Int, porUnidad: BigDecimal, decimales: Int): BigDecimal = BigDecimal(v).divide(porUnidad, decimales, RoundingMode.HALF_UP)

/** Siempre un decimal; el segundo, solo si no es cero. */
private fun texto(n: BigDecimal): String = n.toPlainString().let { if (n.scale() == 2) it.removeSuffix("0") else it }.replace('.', ',')

private fun formatear(v: Int, porUnidad: BigDecimal, simbolo: String, conUnidad: Boolean, unDecimal: Boolean): String =
    texto(redondear(v, porUnidad, if (unDecimal) 1 else 2)) + if (conUnidad) " $simbolo" else ""

private fun signo(s: Int): String = when { s > 0 -> "+"; s < 0 -> MENOS.toString(); else -> "" }

private fun conSigno(v: Int, porUnidad: BigDecimal, simbolo: String, unDecimal: Boolean): String {
    val n = redondear(v, porUnidad, if (unDecimal) 1 else 2)
    return "${signo(n.signum())}${texto(n.abs())} $simbolo"
}
