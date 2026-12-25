package io.github.alexcorrea2001lemon.kilotrazo.domain.registro

import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.enCurso
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val DIA_Y_MES = DateTimeFormatter.ofPattern("d 'de' MMMM", ES)

/** «Marzo 2030, hasta hoy», «Del 4 al 10 de marzo», «2029»… */
fun textoPeriodo(p: Periodo, hoy: LocalDate): String {
    val cola = if (p.enCurso(hoy)) ", hasta hoy" else ""
    return when (p) {
        is Periodo.Semana -> if (cola.isEmpty()) textoRango(p.lunes, p.lunes.plusDays(6), hoy) else "Esta semana$cola"
        is Periodo.Mes -> nombreMes(p.mes) + cola
        is Periodo.Anio -> "${p.anio}$cola"
        Periodo.Todo -> "Todo"
        is Periodo.Fechas -> textoRango(p.desde, p.hasta, hoy)
    }
}

/** «Del 4 al 10 de marzo»: el año solo se dice si no es el actual. */
fun textoRango(desde: LocalDate, hasta: LocalDate, hoy: LocalDate): String = when {
    desde == hasta -> fechaCorta(desde)
    YearMonth.from(desde) == YearMonth.from(hasta) -> "Del ${desde.dayOfMonth} al ${DIA_Y_MES.format(hasta)}" + if (hasta.year != hoy.year) " de ${hasta.year}" else ""
    desde.year == hoy.year && hasta.year == hoy.year -> "Del ${DIA_Y_MES.format(desde)} al ${DIA_Y_MES.format(hasta)}"
    else -> "Del ${fechaCorta(desde)} al ${fechaCorta(hasta)}"
}

private val DIA_CORTO = DateTimeFormatter.ofPattern("d MMM", ES)
private val MES_Y_ANIO = DateTimeFormatter.ofPattern("MMM yyyy", ES)
private val SOLO_MES = DateTimeFormatter.ofPattern("MMM", ES)
private val SOLO_ANIO = DateTimeFormatter.ofPattern("yyyy", ES)
private const val DIAS_CON_DIA = 45L
private const val DIAS_CON_MES = 430L
private const val DIAS_CON_SEMESTRE = 1_100L

/** Las fechas que se escriben bajo la gráfica: unos días sueltos, cada mes, cada medio año o cada año, según lo que abarque. */
fun etiquetasEje(r: ClosedRange<LocalDate>): List<Pair<LocalDate, String>> {
    val dias = ChronoUnit.DAYS.between(r.start, r.endInclusive)
    fun texto(f: LocalDate, formato: DateTimeFormatter) = f to formato.format(f).replace(".", "")
    if (dias <= DIAS_CON_DIA) return listOf(r.start, r.start.plusDays(dias / 2), r.endInclusive).distinct().map { texto(it, DIA_CORTO) }
    val (meses, formato) = when { dias <= DIAS_CON_MES -> 1L to SOLO_MES; dias <= DIAS_CON_SEMESTRE -> 6L to MES_Y_ANIO; else -> 12L to SOLO_ANIO }
    val primero = generateSequence(r.start.withDayOfYear(1)) { it.plusMonths(meses) }.first { it >= r.start }
    val enteros = generateSequence(primero) { it.plusMonths(meses) }.takeWhile { it <= r.endInclusive }.toList()
    // El mes o el año en el que se empieza, si queda bastante de él.
    val conInicio = ChronoUnit.DAYS.between(r.start, primero) * 20 > dias
    return (if (conInicio) listOf(r.start) + enteros else enteros).map { texto(it, formato) }
}

/** Qué textos se escriben, dado dónde empieza y acaba cada uno, para que no se pisen: todos, todos menos el primero, o uno de cada varios. */
fun lasQueCaben(sitios: List<Pair<Float, Float>>, separacion: Float): List<Int> {
    fun caben(l: List<Int>) = l.zipWithNext().all { (a, b) -> sitios[a].second + separacion <= sitios[b].first }
    val todas = sitios.indices.toList()
    if (caben(todas)) return todas
    if (caben(todas.drop(1))) return todas.drop(1)
    return (2 until sitios.size).map { k -> todas.filter { it % k == 0 } }.firstOrNull(::caben) ?: listOf(todas.last())
}
