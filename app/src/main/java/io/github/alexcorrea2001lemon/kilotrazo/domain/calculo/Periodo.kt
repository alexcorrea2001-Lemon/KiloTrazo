package io.github.alexcorrea2001lemon.kilotrazo.domain.calculo

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

sealed interface Periodo {
    data class Semana(val lunes: LocalDate) : Periodo
    data class Mes(val mes: YearMonth) : Periodo
    data class Anio(val anio: Int) : Periodo
    data object Todo : Periodo
    data class Fechas(val desde: LocalDate, val hasta: LocalDate) : Periodo
}

/** [primero] es la fecha del primer registro: de ahí a [hoy] va «Todo». */
fun Periodo.rango(primero: LocalDate, hoy: LocalDate): ClosedRange<LocalDate> = when (this) {
    is Periodo.Semana -> lunes..lunes.plusDays(6)
    is Periodo.Mes -> mes.atDay(1)..mes.atEndOfMonth()
    is Periodo.Anio -> LocalDate.of(anio, 1, 1)..LocalDate.of(anio, 12, 31)
    Periodo.Todo -> primero..maxOf(primero, hoy)
    is Periodo.Fechas -> desde..hasta
}

private fun Periodo.mover(pasos: Int): Periodo? = when (this) {
    is Periodo.Semana -> Periodo.Semana(lunes.plusWeeks(pasos.toLong()))
    is Periodo.Mes -> Periodo.Mes(mes.plusMonths(pasos.toLong()))
    is Periodo.Anio -> Periodo.Anio(anio + pasos)
    Periodo.Todo -> null
    is Periodo.Fechas -> (pasos * (ChronoUnit.DAYS.between(desde, hasta) + 1)).let { Periodo.Fechas(desde.plusDays(it), hasta.plusDays(it)) }
}

/** null en «Todo». Entre dos fechas, el mismo número de días justo antes. */
fun Periodo.anterior(): Periodo? = mover(-1)

/** null si empezaría después de hoy. */
fun Periodo.siguiente(hoy: LocalDate): Periodo? = mover(1)?.takeIf { it.rango(hoy, hoy).start <= hoy }

/** La semana, el mes o el año de hoy: aún no ha terminado. */
fun Periodo.enCurso(hoy: LocalDate): Boolean = when (this) {
    is Periodo.Semana, is Periodo.Mes, is Periodo.Anio -> hoy in rango(hoy, hoy)
    else -> false
}

/** Hasta tres meses, cada día; hasta dos años, medias semanales; más, medias mensuales. */
fun agrupacionPara(r: ClosedRange<LocalDate>): Agrupacion = when (ChronoUnit.DAYS.between(r.start, r.endInclusive) + 1) {
    in 0..92 -> Agrupacion.DIA
    in 93..731 -> Agrupacion.SEMANA
    else -> Agrupacion.MES
}
