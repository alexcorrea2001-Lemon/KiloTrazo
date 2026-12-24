package io.github.alexcorrea2001lemon.kilotrazo.domain.sync

import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.LIMITES_PESO
import io.github.alexcorrea2001lemon.kilotrazo.domain.texto.claveTexto
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

/** Una celda tal y como la da Google, sin formato. */
data class Celda(val texto: String, val esNumero: Boolean = false)

/** Un peso como cabe en la hoja: la hora, sin segundos. Igual venga del móvil o de la hoja, para poder compararlos. */
data class PesoHoja(val fecha: LocalDate, val hora: LocalTime?, val gramos: Int, val notas: String = "")

/**
 * Una fila de la pestaña «Peso»; [fila] empieza en 1, como en la hoja. Sin [peso], o no se entiende ([error]) o tiene las celdas
 * borradas pero conserva su identificador oculto ([vacia]).
 */
data class FilaHoja(val fila: Int, val id: String?, val peso: PesoHoja? = null, val error: String? = null, val vacia: Boolean = false)

/** La última columna va oculta: enlaza cada fila con su registro. */
val TITULOS = listOf("Fecha", "Hora", "Peso (kg)", "Notas", "id")

/** Si se ha movido o insertado una columna, no se lee ni se escribe nada. */
fun cabeceraValida(celdas: List<Celda>): Boolean = celdas.size >= TITULOS.size && TITULOS.indices.all { claveTexto(celdas[it].texto) == claveTexto(TITULOS[it]) }

private class NoVale(val motivo: String) : Exception(motivo)

/** Los días de las hojas de cálculo se cuentan desde el 30-12-1899. */
private val ORIGEN = LocalDate.of(1899, 12, 30)
/** Antes de este año es un número suelto en la columna de la fecha: 78 sería el 18-3-1900. */
private const val PRIMER_ANIO = 1905
private const val MINUTOS_DIA = 24 * 60
private val FECHAS = listOf("d/M/uuuu", "d-M-uuuu", "uuuu-M-d").map { DateTimeFormatter.ofPattern(it).withResolverStyle(ResolverStyle.STRICT) }
private val HORA = Regex("""(\d{1,2}):(\d{2})(?::\d{2})?""")
private val PESO = Regex("""(\d{1,4}(?:[.,]\d{1,6})?)\s*(?:kg)?""", RegexOption.IGNORE_CASE)
private val MIL = BigDecimal(1_000)

/** Las filas con algo escrito, sin la cabecera. */
fun leerFilas(celdas: List<List<Celda>>, hoy: LocalDate): List<FilaHoja> = celdas.withIndex().drop(1).mapNotNull { (i, fila) ->
    val visibles = List(TITULOS.size - 1) { fila.getOrNull(it) ?: Celda("") }
    val id = fila.getOrNull(TITULOS.size - 1)?.texto?.trim()?.takeIf { it.isNotEmpty() }
    if (visibles.all { it.texto.isBlank() }) return@mapNotNull id?.let { FilaHoja(i + 1, it, vacia = true) }
    try {
        FilaHoja(i + 1, id, PesoHoja(leerFecha(visibles[0], hoy), leerHora(visibles[1]), leerGramos(visibles[2]), limpia(visibles[3].texto)))
    } catch (e: NoVale) {
        FilaHoja(i + 1, id, error = e.motivo)
    }
}

private fun leerFecha(c: Celda, hoy: LocalDate): LocalDate {
    val t = c.texto.trim()
    if (t.isEmpty()) throw NoVale("falta la fecha")
    val f = if (c.esNumero) t.toDoubleOrNull()?.takeIf { it in 0.0..100_000.0 }?.let { ORIGEN.plusDays(it.toLong()) }
    else FECHAS.firstNotNullOfOrNull { runCatching { LocalDate.parse(t, it) }.getOrNull() }
    if (f == null || f.year < PRIMER_ANIO) throw NoVale("la fecha «${breve(t)}» no se entiende")
    if (f > hoy) throw NoVale("la fecha es futura")
    return f
}

private fun leerHora(c: Celda): LocalTime? {
    val t = c.texto.trim()
    if (t.isEmpty()) return null
    if (c.esNumero) {
        val n = t.toDoubleOrNull()
        if (n != null && n >= 0.0 && n < 1.0) return Math.round(n * MINUTOS_DIA).toInt().coerceAtMost(MINUTOS_DIA - 1).let { LocalTime.of(it / 60, it % 60) }
    } else HORA.matchEntire(t)?.destructured?.let { (h, m) -> if (h.toInt() < 24 && m.toInt() < 60) return LocalTime.of(h.toInt(), m.toInt()) }
    throw NoVale("la hora «${breve(t)}» no se entiende")
}

private fun leerGramos(c: Celda): Int {
    val t = c.texto.trim()
    if (t.isEmpty()) throw NoVale("falta el peso")
    val n = if (c.esNumero) t.toDoubleOrNull()?.takeIf { it.isFinite() }?.let { t.toBigDecimalOrNull() } else PESO.matchEntire(t)?.groupValues?.get(1)?.replace(',', '.')?.toBigDecimalOrNull()
    if (n == null) throw NoVale("el peso «${breve(t)}» no se entiende")
    if (n < BigDecimal(2) || n > BigDecimal(500)) throw NoVale("el peso debe estar entre 2 y 500 kg")
    return (n * MIL).setScale(0, RoundingMode.HALF_UP).toInt().also { check(it in LIMITES_PESO) }
}

/** Para enseñarlo en un aviso: en una línea y sin alargarse. */
private fun breve(t: String) = t.replace(Regex("\\s+"), " ").let { if (it.length > 20) it.take(20) + "…" else it }

private fun limpia(notas: String) = notas.replace("\r\n", "\n").trim()

/** Lo que se escribe en la fila. El peso va exacto, con sus gramos: la hoja enseña los decimales justos, pero no pierde ninguno. */
fun PesoHoja.celdas(id: String): List<Celda> = listOf(
    Celda((fecha.toEpochDay() - ORIGEN.toEpochDay()).toString(), true),
    if (hora == null) Celda("") else Celda(BigDecimal(hora.hour * 60 + hora.minute).divide(BigDecimal(MINUTOS_DIA), 12, RoundingMode.HALF_UP).sinCeros(), true),
    Celda(BigDecimal(gramos).divide(MIL).sinCeros(), true),
    Celda(notas),
    Celda(id),
)

private fun BigDecimal.sinCeros() = stripTrailingZeros().toPlainString()

/** Como lo compara la sincronización: sin segundos y con las notas limpias. */
fun pesoHoja(fecha: LocalDate, hora: LocalTime?, gramos: Int, notas: String) = PesoHoja(fecha, hora?.let { LocalTime.of(it.hour, it.minute) }, gramos, limpia(notas))

/** Para guardarlo en una sola columna. */
fun PesoHoja.aTexto(): String = "${fecha.toEpochDay()}|${hora?.let { it.hour * 60 + it.minute } ?: ""}|$gramos|$notas"

fun pesoHojaDe(texto: String): PesoHoja = texto.split("|", limit = 4).let { (f, h, g, n) -> PesoHoja(LocalDate.ofEpochDay(f.toLong()), h.toIntOrNull()?.let { LocalTime.of(it / 60, it % 60) }, g.toInt(), n) }
