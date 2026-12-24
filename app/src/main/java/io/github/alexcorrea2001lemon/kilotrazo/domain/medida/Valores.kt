package io.github.alexcorrea2001lemon.kilotrazo.domain.medida

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

class ValorInvalido(val motivo: String) : IllegalArgumentException(motivo)

/** Gramos: de 2 a 500 kg. */
val LIMITES_PESO = 2_000..500_000

/** Décimas de milímetro: de 1 a 300 cm. */
val LIMITES_LONGITUD = 100..30_000

private const val MENOS = '−'
private val NUMERO = Regex("[0-9]+(?:[.,]([0-9]*))?")

/** «78,4» → 78400 g. Admite coma o punto y hasta dos decimales. */
fun leerPeso(texto: String, u: UnidadPeso): Result<Int> = leer(texto, u.gramos, u.simbolo, LIMITES_PESO, "El peso")

/** «84,5» → 8450 décimas de milímetro. */
fun leerLongitud(texto: String, u: UnidadLongitud): Result<Int> = leer(texto, u.decimasMm, u.simbolo, LIMITES_LONGITUD, "La medida")

fun formatearPeso(gramos: Int, u: UnidadPeso, conUnidad: Boolean = true): String = formatear(gramos, u.gramos, u.simbolo, conUnidad)

fun formatearLongitud(decimasMm: Int, u: UnidadLongitud, conUnidad: Boolean = true): String =
    formatear(decimasMm, u.decimasMm, u.simbolo, conUnidad)

fun formatearDiferenciaPeso(gramos: Int, u: UnidadPeso): String = conSigno(gramos, u.gramos, u.simbolo)

fun formatearDiferenciaLongitud(decimasMm: Int, u: UnidadLongitud): String = conSigno(decimasMm, u.decimasMm, u.simbolo)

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

private fun centesimas(v: Int, porUnidad: BigDecimal): BigDecimal = BigDecimal(v).divide(porUnidad, 2, RoundingMode.HALF_UP)

/** Siempre un decimal; el segundo, solo si no es cero. */
private fun texto(centesimas: BigDecimal): String = centesimas.toPlainString().removeSuffix("0").replace('.', ',')

private fun formatear(v: Int, porUnidad: BigDecimal, simbolo: String, conUnidad: Boolean): String =
    texto(centesimas(v, porUnidad)) + if (conUnidad) " $simbolo" else ""

private fun conSigno(v: Int, porUnidad: BigDecimal, simbolo: String): String {
    val c = centesimas(v, porUnidad)
    val signo = when (c.signum()) { 1 -> "+"; -1 -> MENOS.toString(); else -> "" }
    return "$signo${texto(c.abs())} $simbolo"
}
