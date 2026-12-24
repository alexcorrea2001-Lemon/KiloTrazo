package io.github.alexcorrea2001lemon.kilotrazo.domain.sync

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

private const val DIARIAS = 7
private const val SEMANALES = 4
private const val MENSUALES = 12
private const val ANTES_DE_VOLVER = 3
private val FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
private val NOMBRE = Regex("""KiloTrazo_(copia|antes_de_volver)_(\d{4}-\d{2}-\d{2}_\d{2}-\d{2}-\d{2})\.kilotrazo""")

/** «KiloTrazo_copia_2030-03-15_21-30-00.kilotrazo» */
fun nombreCopia(f: LocalDateTime, antesDeVolver: Boolean = false): String = "KiloTrazo_${if (antesDeVolver) "antes_de_volver" else "copia"}_${FORMATO.format(f)}.kilotrazo"

/** La que se hace de lo que hay justo antes de volver a otra copia. */
fun esAntesDeVolver(nombre: String): Boolean = NOMBRE.matchEntire(nombre)?.groupValues?.get(1) == "antes_de_volver"

/** null si se le ha cambiado el nombre: esa copia no se borra nunca. */
fun fechaDeCopia(nombre: String): LocalDateTime? = NOMBRE.matchEntire(nombre)?.groupValues?.get(2)?.let { runCatching { LocalDateTime.parse(it, FORMATO) }.getOrNull() }

/**
 * Se conserva la última copia de cada uno de los 7 últimos días con copia, de las 4 últimas semanas y de los 12 últimos meses. Las de antes
 * de volver a otra copia van aparte: quedan las 3 últimas. Así una copia del mismo día no se las lleva.
 */
fun <T> copiasQueSobran(copias: List<T>, nombre: (T) -> String): List<T> {
    val fecha = { x: T -> fechaDeCopia(nombre(x)) }
    val (antes, fechadas) = copias.filter { fecha(it) != null }.sortedByDescending { fecha(it) }.partition { esAntesDeVolver(nombre(it)) }
    fun ultimas(n: Int, grupo: (LocalDateTime) -> Any) = fechadas.groupBy { grupo(fecha(it)!!) }.values.take(n).map { it.first() }
    val quedan = (ultimas(DIARIAS) { it.toLocalDate() } + ultimas(SEMANALES) { it.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) } + ultimas(MENSUALES) { it.year to it.month }).toSet()
    return fechadas.filter { it !in quedan } + antes.drop(ANTES_DE_VOLVER)
}
