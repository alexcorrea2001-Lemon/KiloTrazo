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

private const val MESES_INICIO = 6L
private const val DIAS_MINIMOS = 7L

/** Los seis meses que se miran en Inicio. */
fun seisMeses(hoy: LocalDate): ClosedRange<LocalDate> = hoy.minusMonths(MESES_INICIO)..hoy

/** De esos seis meses, desde el primer peso y al menos una semana: así la gráfica no empieza con un hueco. */
fun ventanaInicio(fechas: List<LocalDate>, hoy: LocalDate): ClosedRange<LocalDate> {
    val primera = fechas.filter { it in seisMeses(hoy) }.minOrNull() ?: hoy
    return minOf(primera, hoy.minusDays(DIAS_MINIMOS - 1))..hoy
}

/** Hasta tres meses, cada día; hasta dos años, medias semanales; más, medias mensuales. */
fun agrupacionPara(r: ClosedRange<LocalDate>): Agrupacion = when (ChronoUnit.DAYS.between(r.start, r.endInclusive) + 1) {
    in 0..92 -> Agrupacion.DIA
    in 93..731 -> Agrupacion.SEMANA
    else -> Agrupacion.MES
}

/** Agrupar por semanas una sola semana no dice nada: solo se ofrece lo que da más de un punto. */
fun agrupacionesPara(r: ClosedRange<LocalDate>): List<Agrupacion> {
    val dias = ChronoUnit.DAYS.between(r.start, r.endInclusive) + 1
    return listOfNotNull(
        Agrupacion.DIA,
        Agrupacion.SEMANA.takeIf { dias > 7 },
        Agrupacion.MES.takeIf { dias > 31 },
        Agrupacion.ANIO.takeIf { dias > 366 },
    )
}

enum class ClasePeriodo { SEMANA, MES, ANIO, TODO, FECHAS }

val Periodo.clase: ClasePeriodo get() = when (this) {
    is Periodo.Semana -> ClasePeriodo.SEMANA
    is Periodo.Mes -> ClasePeriodo.MES
    is Periodo.Anio -> ClasePeriodo.ANIO
    Periodo.Todo -> ClasePeriodo.TODO
    is Periodo.Fechas -> ClasePeriodo.FECHAS
}

/** Otra clase de periodo en la misma época: de enero de 2029 a «Año» se va a 2029, no al año de hoy. */
fun Periodo.convertir(a: ClasePeriodo, primero: LocalDate, hoy: LocalDate): Periodo {
    val r = rango(primero, hoy)
    // Una semana pasada que cruza dos meses es del mes de su lunes: así «Mes → Semana → Mes» vuelve al mismo sitio.
    val fin = if (this is Periodo.Semana && !enCurso(hoy) && a != ClasePeriodo.FECHAS) lunes else minOf(r.endInclusive, hoy)
    return when (a) {
        ClasePeriodo.SEMANA -> Periodo.Semana(lunesDe(fin))
        ClasePeriodo.MES -> Periodo.Mes(YearMonth.from(fin))
        ClasePeriodo.ANIO -> Periodo.Anio(fin.year)
        ClasePeriodo.TODO -> Periodo.Todo
        ClasePeriodo.FECHAS -> Periodo.Fechas(minOf(r.start, fin), fin)
    }
}

/** Para guardarlo en el estado de la pantalla: «M_2030-03», «F_2030-03-01_2030-03-15»… */
fun Periodo.aTexto(): String = when (this) {
    is Periodo.Semana -> "S_$lunes"
    is Periodo.Mes -> "M_$mes"
    is Periodo.Anio -> "A_$anio"
    Periodo.Todo -> "T"
    is Periodo.Fechas -> "F_${desde}_$hasta"
}

/** null si el texto no es un periodo. */
fun periodoDe(texto: String?): Periodo? = runCatching {
    val p = texto.orEmpty().split('_')
    when (p[0]) {
        "S" -> Periodo.Semana(lunesDe(LocalDate.parse(p[1])))
        "M" -> Periodo.Mes(YearMonth.parse(p[1]))
        "A" -> Periodo.Anio(p[1].toInt())
        "T" -> Periodo.Todo
        "F" -> Periodo.Fechas(LocalDate.parse(p[1]), LocalDate.parse(p[2]))
        else -> null
    }
}.getOrNull()
