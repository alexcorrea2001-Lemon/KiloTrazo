package io.github.alexcorrea2001lemon.kilotrazo.domain.calculo

import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaLarga
import java.time.LocalDate
import java.time.YearMonth

/** Las semanas del mes, de lunes a domingo; null en los huecos de antes y de después. */
fun rejilla(mes: YearMonth): List<List<LocalDate?>> {
    val huecos = mes.atDay(1).dayOfWeek.value - 1
    return (List<LocalDate?>(huecos) { null } + (1..mes.lengthOfMonth()).map(mes::atDay)).chunked(7).map { it + List(7 - it.size) { null } }
}

/** [descripcion] es lo que lee TalkBack. */
data class DiaUi(val fecha: LocalDate, val conPeso: Boolean, val esHoy: Boolean, val futuro: Boolean, val descripcion: String)

fun diasDe(mes: YearMonth, hoy: LocalDate, conPeso: Set<LocalDate>): List<List<DiaUi?>> =
    rejilla(mes).map { semana -> semana.map { f -> f?.let { diaUi(it, hoy, it in conPeso) } } }

private fun diaUi(f: LocalDate, hoy: LocalDate, peso: Boolean): DiaUi {
    val fecha = fechaLarga(f).substringBeforeLast(" de ") // el año ya está en el título del mes
    val que = when { f > hoy -> "día futuro"; peso -> "con peso"; else -> "sin peso" }
    return DiaUi(f, peso, f == hoy, f > hoy, (if (f == hoy) "Hoy, ${fecha.replaceFirstChar { it.lowercase() }}" else fecha) + ": $que")
}
