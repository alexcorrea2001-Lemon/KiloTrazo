package io.github.alexcorrea2001lemon.kilotrazo.domain.registro

import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

val ES: Locale = Locale.forLanguageTag("es-ES")

private val DIA_MES = DateTimeFormatter.ofPattern("EEEE d MMM", ES)
private val CORTA = DateTimeFormatter.ofPattern("d MMM yyyy", ES)
private val LARGA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ES)
private val HORA = DateTimeFormatter.ofPattern("H:mm")

private fun String.mayuscula() = replaceFirstChar { it.titlecase(ES) }

/** «Marzo 2030» */
fun nombreMes(ym: YearMonth): String = "${ym.month.getDisplayName(TextStyle.FULL_STANDALONE, ES).mayuscula()} ${ym.year}"

/** «Hoy», «Ayer» o «Martes 12 mar»; con el año si no es el actual. */
fun fechaCabecera(f: LocalDate, hoy: LocalDate): String = when (f) {
    hoy -> "Hoy"
    hoy.minusDays(1) -> "Ayer"
    else -> DIA_MES.format(f).replace(".", "").mayuscula() + if (f.year != hoy.year) " ${f.year}" else ""
}

private val MES = DateTimeFormatter.ofPattern("MMM", ES)

/** «Hoy», «Ayer» o «Martes». */
fun diaSemana(f: LocalDate, hoy: LocalDate): String = when (f) { hoy -> "Hoy"; hoy.minusDays(1) -> "Ayer"; else -> f.dayOfWeek.getDisplayName(TextStyle.FULL, ES).mayuscula() }

/** «mar» */
fun mesCorto(f: LocalDate): String = MES.format(f).replace(".", "")

/** «15 mar»; con el año si no es el actual. */
fun fechaBreve(f: LocalDate, hoy: LocalDate): String = if (f.year == hoy.year) "${f.dayOfMonth} ${mesCorto(f)}" else fechaCorta(f)

/** «15 mar 2030» */
fun fechaCorta(f: LocalDate): String = CORTA.format(f).replace(".", "")

/** «Viernes 15 de marzo de 2030» */
fun fechaLarga(f: LocalDate): String = LARGA.format(f).mayuscula()

/** «Viernes 15 de marzo»; con el año si no es el actual. */
fun fechaDia(f: LocalDate, hoy: LocalDate): String = if (f.year == hoy.year) fechaLarga(f).substringBeforeLast(" de ") else fechaLarga(f)

fun textoHora(h: LocalTime): String = HORA.format(h)

/** «Hoy, 8:12» */
fun textoFecha(f: LocalDate, hora: LocalTime?, hoy: LocalDate): String =
    fechaCabecera(f, hoy) + if (hora != null) ", ${textoHora(hora)}" else ""

/** «−0,3 kg desde el martes». Con una semana o más se dice la fecha: «el martes» podría ser cualquiera. */
fun textoVariacion(diferencia: String, anterior: LocalDate, hoy: LocalDate): String = when (ChronoUnit.DAYS.between(anterior, hoy)) {
    1L -> "$diferencia desde ayer"
    in 2L..6L -> "$diferencia desde el ${anterior.dayOfWeek.getDisplayName(TextStyle.FULL, ES)}"
    else -> "$diferencia desde el ${fechaBreve(anterior, hoy)}"
}
