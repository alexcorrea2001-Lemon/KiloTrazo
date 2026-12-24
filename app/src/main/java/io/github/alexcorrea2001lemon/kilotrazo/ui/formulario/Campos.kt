package io.github.alexcorrea2001lemon.kilotrazo.ui.formulario

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaCorta
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaLarga
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoHora
import io.github.alexcorrea2001lemon.kilotrazo.ui.bloqueo.LocalBloqueada
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Dialogo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalPreferenciasUi
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

private const val LISTO = "Guardar"
private val FILAS = listOf(listOf("7", "8", "9", "⌫"), listOf("4", "5", "6", "+"), listOf("1", "2", "3", "−"), listOf(",", "0", LISTO))

/** Teclado numérico grande. «+» y «−» mueven una décima. */
@Composable
fun TecladoValor(alPulsar: (String) -> Unit, alListo: () -> Unit, listoActivo: Boolean, modifier: Modifier = Modifier) {
    val haptica = LocalHapticFeedback.current
    val vibrar = LocalPreferenciasUi.current.vibracion
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
        FILAS.forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(Espacio.xs)) {
                fila.forEach { k ->
                    val esListo = k == LISTO
                    val fondo = when {
                        esListo -> MaterialTheme.colorScheme.primary.copy(alpha = if (listoActivo) 1f else 0.4f)
                        k == "+" || k == "−" || k == "⌫" -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    Box(
                        Modifier.weight(if (esListo) 2f else 1f).heightIn(min = 54.dp).clip(MaterialTheme.shapes.small).background(fondo)
                            .clickable(enabled = !esListo || listoActivo, role = Role.Button) {
                                if (vibrar) haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (esListo) alListo() else alPulsar(k)
                            }
                            .semantics {
                                contentDescription = when (k) { "⌫" -> "Borrar"; "+" -> "Sumar una décima"; "−" -> "Restar una décima"; "," -> "Coma"; else -> k }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            when (k) { "+" -> "+0,1"; "−" -> "−0,1"; else -> k },
                            style = if (k == "+" || k == "−" || esListo) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                            fontWeight = if (esListo) FontWeight.Bold else FontWeight.Medium, maxLines = 1,
                            color = if (esListo) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

/** Chip con la hora; al tocarlo se cambia o se quita. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorHora(hora: LocalTime?, alCambiar: (LocalTime?) -> Unit) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    FilterChip(
        selected = hora != null, onClick = { abierto = true }, leadingIcon = { Icon(Iconos.Hora, null) },
        label = { Text(hora?.let(::textoHora) ?: "Sin hora") },
    )
    if (abierto) {
        val estado = rememberTimePickerState(hora?.hour ?: 8, hora?.minute ?: 0, is24Hour = true)
        Dialogo(
            onDismissRequest = { abierto = false },
            title = { Text("Hora") },
            text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(estado) } },
            confirmButton = { Button(onClick = { alCambiar(LocalTime.of(estado.hour, estado.minute)); abierto = false }) { Text("Aceptar") } },
            dismissButton = { TextButton(onClick = { alCambiar(null); abierto = false }) { Text("Sin hora") } },
        )
    }
}

@Composable
fun CampoNotas(notas: String, alCambiar: (String) -> Unit, modifier: Modifier = Modifier) = OutlinedTextField(
    notas, alCambiar, label = { Text("Notas (opcional)") }, maxLines = 4, modifier = modifier.fillMaxWidth(),
    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
)

/** Hoy · Ayer · Otra fecha (calendario). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorFecha(fecha: LocalDate, hoy: LocalDate, alCambiar: (LocalDate) -> Unit) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
        Text("Fecha: ${fechaLarga(fecha).replaceFirstChar { it.lowercase() }}", style = MaterialTheme.typography.bodySmall, color = LocalColoresKiloTrazo.current.textoSuave, modifier = Modifier.padding(start = Espacio.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
            FilterChip(selected = fecha == hoy, onClick = { alCambiar(hoy) }, label = { Text("Hoy") })
            FilterChip(selected = fecha == hoy.minusDays(1), onClick = { alCambiar(hoy.minusDays(1)) }, label = { Text("Ayer") })
            val otra = fecha != hoy && fecha != hoy.minusDays(1)
            FilterChip(
                selected = otra, onClick = { abierto = true },
                leadingIcon = { Icon(Iconos.Calendario, null) },
                label = { Text(if (otra) fechaCorta(fecha) else "Otra fecha") },
            )
        }
    }
    if (abierto) {
        val estado = rememberDatePickerState(
            initialSelectedDateMillis = fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate() <= hoy
                override fun isSelectableYear(year: Int) = year <= hoy.year
            },
        )
        if (!LocalBloqueada.current) DatePickerDialog(
            onDismissRequest = { abierto = false },
            confirmButton = {
                TextButton(onClick = {
                    estado.selectedDateMillis?.let { alCambiar(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    abierto = false
                }) { Text("Aceptar") }
            },
            dismissButton = { TextButton(onClick = { abierto = false }) { Text("Cancelar") } },
        ) { DatePicker(state = estado) }
    }
}

@Composable
fun DialogoNombre(titulo: String, inicial: String = "", alCerrar: () -> Unit, alAceptar: (String) -> Unit) {
    var texto by remember { mutableStateOf(TextFieldValue(inicial, TextRange(inicial.length))) }
    val foco = remember { FocusRequester() }
    // El teclado se abre solo y la tecla Intro guarda: escribir el nombre y listo.
    LaunchedEffect(Unit) { delay(150); runCatching { foco.requestFocus() } }
    Dialogo(
        onDismissRequest = alCerrar,
        title = { Text(titulo) },
        text = {
            OutlinedTextField(
                texto, { texto = it }, singleLine = true, label = { Text("Nombre") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (texto.text.isNotBlank()) alAceptar(texto.text.trim()) }),
                modifier = Modifier.fillMaxWidth().focusRequester(foco),
            )
        },
        confirmButton = { Button(onClick = { alAceptar(texto.text.trim()) }, enabled = texto.text.isNotBlank()) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
    )
}
