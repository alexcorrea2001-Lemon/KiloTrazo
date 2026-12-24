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
private val MES_CORTO = DateTimeFormatter.ofPattern("MMM yyyy", ES)
private const val DIAS_CON_ANIO = 400

/** Las fechas que se escriben bajo la gráfica: la primera, la del medio y la última, sin repetir. */
fun etiquetasEje(r: ClosedRange<LocalDate>): List<Pair<LocalDate, String>> {
    val dias = ChronoUnit.DAYS.between(r.start, r.endInclusive)
    val formato = if (dias > DIAS_CON_ANIO) MES_CORTO else DIA_CORTO
    return listOf(r.start, r.start.plusDays(dias / 2), r.endInclusive).distinct().map { it to formato.format(it).replace(".", "") }
}
