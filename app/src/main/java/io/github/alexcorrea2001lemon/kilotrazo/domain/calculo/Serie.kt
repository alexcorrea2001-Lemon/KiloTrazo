package io.github.alexcorrea2001lemon.kilotrazo.domain.calculo

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/** Un registro: gramos o décimas de milímetro en una fecha. */
data class Punto(val fecha: LocalDate, val valor: Int)

/** La media se guarda como suma y cantidad: así comparar dos medias no arrastra redondeos. */
data class Media(val suma: Long, val n: Int) {
    val valor: Int get() = dividir(suma, n.toLong()).toInt()
}

/** null si no hay registros: un periodo vacío no vale cero. */
fun media(puntos: List<Punto>): Media? = if (puntos.isEmpty()) null else Media(puntos.sumOf { it.valor.toLong() }, puntos.size)

/** a − b, redondeado solo al final. */
fun diferencia(a: Media, b: Media): Int = dividir(a.suma * b.n - b.suma * a.n, a.n.toLong() * b.n).toInt()

/** Al entero más cercano; las mitades, hacia fuera, para que subir y bajar lo mismo dé el mismo número. */
internal fun dividir(a: Long, b: Long): Long = if (a >= 0) (a * 2 + b) / (b * 2) else -((-a * 2 + b) / (b * 2))

enum class Agrupacion { DIA, SEMANA, MES, ANIO }

/** Un día, semana, mes o año con registros y su media. */
data class Tramo(val desde: LocalDate, val hasta: LocalDate, val valor: Int, val n: Int)

fun lunesDe(f: LocalDate): LocalDate = f.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

private fun Agrupacion.inicio(f: LocalDate): LocalDate = when (this) {
    Agrupacion.DIA -> f
    Agrupacion.SEMANA -> lunesDe(f)
    Agrupacion.MES -> f.withDayOfMonth(1)
    Agrupacion.ANIO -> f.withDayOfYear(1)
}

private fun Agrupacion.fin(inicio: LocalDate): LocalDate = when (this) {
    Agrupacion.DIA -> inicio
    Agrupacion.SEMANA -> inicio.plusDays(6)
    Agrupacion.MES -> YearMonth.from(inicio).atEndOfMonth()
    Agrupacion.ANIO -> inicio.plusYears(1).minusDays(1)
}

/** En orden de fecha. Los tramos sin registros no aparecen: nunca se inventa un valor. */
fun agrupar(puntos: List<Punto>, por: Agrupacion): List<Tramo> =
    puntos.groupBy { por.inicio(it.fecha) }.map { (inicio, dentro) -> Tramo(inicio, por.fin(inicio), media(dentro)!!.valor, dentro.size) }.sortedBy { it.desde }
