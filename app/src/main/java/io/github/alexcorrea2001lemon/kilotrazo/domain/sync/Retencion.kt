package io.github.alexcorrea2001lemon.kilotrazo.domain.sync

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

private const val DIARIAS = 7
private const val SEMANALES = 4
private const val MENSUALES = 12
private val FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
private val NOMBRE = Regex("""KiloTrazo_copia_(\d{4}-\d{2}-\d{2}_\d{2}-\d{2}-\d{2})\.kilotrazo""")

/** «KiloTrazo_copia_2030-03-15_21-30-00.kilotrazo» */
fun nombreCopia(f: LocalDateTime): String = "KiloTrazo_copia_${FORMATO.format(f)}.kilotrazo"

/** null si se le ha cambiado el nombre: esa copia no se borra nunca. */
fun fechaDeCopia(nombre: String): LocalDateTime? = NOMBRE.matchEntire(nombre)?.groupValues?.get(1)?.let { runCatching { LocalDateTime.parse(it, FORMATO) }.getOrNull() }

/** Se conserva la última copia de cada uno de los 7 últimos días con copia, de las 4 últimas semanas y de los 12 últimos meses. */
fun <T> copiasQueSobran(copias: List<T>, fecha: (T) -> LocalDateTime?): List<T> {
    val fechadas = copias.filter { fecha(it) != null }.sortedByDescending { fecha(it) }
    fun ultimas(n: Int, grupo: (LocalDateTime) -> Any) = fechadas.groupBy { grupo(fecha(it)!!) }.values.take(n).map { it.first() }
    val quedan = (ultimas(DIARIAS) { it.toLocalDate() } + ultimas(SEMANALES) { it.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) } + ultimas(MENSUALES) { it.year to it.month }).toSet()
    return fechadas.filter { it !in quedan }
}
