package io.github.alexcorrea2001lemon.kilotrazo.ui.comun

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.ClasePeriodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.lunesDe
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.rango
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.ES
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.nombreMes
import io.github.alexcorrea2001lemon.kilotrazo.ui.bloqueo.LocalBloqueada
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.ZoneOffset

private fun ms(f: LocalDate?) = f?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
private fun dia(ms: Long?) = ms?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }

@OptIn(ExperimentalMaterial3Api::class)
private class Hasta(val hoy: LocalDate) : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long) = dia(utcTimeMillis)!! <= hoy
    override fun isSelectableYear(year: Int) = year <= hoy.year
}

@OptIn(ExperimentalMaterial3Api::class)
private object Cualquiera : SelectableDates

/** Elegir entre dos fechas; con una sola, solo ese día. Con [hoy] no se puede pasar de él; con [alQuitar] hay un botón «Todas». */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RangoFechas(desde: LocalDate?, hasta: LocalDate?, alCerrar: () -> Unit, hoy: LocalDate? = null, alQuitar: (() -> Unit)? = null, alElegir: (LocalDate, LocalDate) -> Unit) {
    if (LocalBloqueada.current) return
    val estado = rememberDateRangePickerState(ms(desde), ms(hasta), selectableDates = hoy?.let(::Hasta) ?: Cualquiera)
    DatePickerDialog(
        onDismissRequest = alCerrar,
        confirmButton = {
            TextButton(enabled = estado.selectedStartDateMillis != null, onClick = {
                dia(estado.selectedStartDateMillis)?.let { a -> alElegir(a, dia(estado.selectedEndDateMillis) ?: a) }
            }) { Text("Aplicar") }
        },
        dismissButton = { if (alQuitar != null) TextButton(onClick = alQuitar) { Text("Todas") } else TextButton(onClick = alCerrar) { Text("Cancelar") } },
    ) {
        DateRangePicker(estado, Modifier.weight(1f), title = { Text("Elige las fechas", Modifier.padding(start = Espacio.xxl, top = Espacio.l)) })
    }
}

/** Elegir un periodo de la misma [clase]: una semana (tocando cualquiera de sus días), un mes, un año o dos fechas. */
@Composable
fun SelectorPeriodo(clase: ClasePeriodo, actual: Periodo, primero: LocalDate, hoy: LocalDate, alCerrar: () -> Unit, alElegir: (Periodo) -> Unit) {
    val r = actual.rango(primero, hoy)
    val fin = minOf(r.endInclusive, hoy)
    when (clase) {
        ClasePeriodo.SEMANA -> SelectorDia(minOf(r.start, hoy), hoy, "Toca un día de la semana que quieras", alCerrar) { alElegir(Periodo.Semana(lunesDe(it))) }
        ClasePeriodo.MES -> SelectorMes(YearMonth.from(fin), YearMonth.from(primero), hoy, alCerrar) { alElegir(Periodo.Mes(it)) }
        ClasePeriodo.ANIO -> SelectorAnio(fin.year, primero.year, hoy.year, alCerrar) { alElegir(Periodo.Anio(it)) }
        ClasePeriodo.TODO, ClasePeriodo.FECHAS -> RangoFechas(minOf(r.start, fin), fin, alCerrar, hoy) { a, b -> alElegir(Periodo.Fechas(a, b)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorDia(inicial: LocalDate, hoy: LocalDate, titulo: String, alCerrar: () -> Unit, alElegir: (LocalDate) -> Unit) {
    if (LocalBloqueada.current) return
    val estado = rememberDatePickerState(ms(inicial), selectableDates = Hasta(hoy))
    DatePickerDialog(
        onDismissRequest = alCerrar,
        confirmButton = { TextButton(enabled = estado.selectedDateMillis != null, onClick = { dia(estado.selectedDateMillis)?.let(alElegir) }) { Text("Aceptar") } },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
    ) { DatePicker(estado, title = { Text(titulo, Modifier.padding(start = Espacio.xxl, top = Espacio.l, end = Espacio.l)) }) }
}

/** Año con flechas y los doce meses. De [primero] a hoy. */
@Composable
fun SelectorMes(actual: YearMonth, primero: YearMonth, hoy: LocalDate, alCerrar: () -> Unit, alElegir: (YearMonth) -> Unit) = Panel(alCerrar) { MesesDelAnio(actual, primero, hoy, alElegir = alElegir) }

@Composable
fun MesesDelAnio(actual: YearMonth, primero: YearMonth, hoy: LocalDate, modifier: Modifier = Modifier, alElegir: (YearMonth) -> Unit) {
    var anio by rememberSaveable { mutableIntStateOf(actual.year) }
    val ultimo = YearMonth.from(hoy)
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { anio-- }, enabled = anio > primero.year) { Icon(Iconos.ChevronIzq, "Año anterior") }
            Text("$anio", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            IconButton(onClick = { anio++ }, enabled = anio < ultimo.year) { Icon(Iconos.ChevronDer, "Año siguiente") }
        }
        Column {
            Month.entries.chunked(3).forEach { fila ->
                Row(horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
                    fila.forEach { m ->
                        val ym = YearMonth.of(anio, m)
                        FilterChip(
                            ym == actual, { alElegir(ym) }, enabled = ym in primero..ultimo,
                            label = { Text(m.getDisplayName(TextStyle.SHORT_STANDALONE, ES).replace(".", "").replaceFirstChar { it.titlecase(ES) }, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics { contentDescription = nombreMes(ym) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectorAnio(actual: Int, primero: Int, ultimo: Int, alCerrar: () -> Unit, alElegir: (Int) -> Unit) = Panel(alCerrar) {
    Text("Elige el año", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
        (ultimo downTo minOf(primero, ultimo)).forEach { a -> FilterChip(a == actual, { alElegir(a) }, { Text("$a") }) }
    }
}
