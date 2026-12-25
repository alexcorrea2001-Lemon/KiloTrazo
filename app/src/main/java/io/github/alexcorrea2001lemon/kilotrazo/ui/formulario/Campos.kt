package io.github.alexcorrea2001lemon.kilotrazo.ui.formulario

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoHora
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonPrincipal
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Calendario
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Dialogo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.NumeroDia
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Panel
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.degradado
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import java.time.LocalDate
import java.time.LocalTime

/** El día y la hora de un peso, en una sola ventana. Los días que ya tienen uno llevan un punto. */
@Composable
fun PanelFechaHora(fecha: LocalDate, hora: LocalTime?, hoy: LocalDate, conPeso: Set<LocalDate>, alFecha: (LocalDate) -> Unit, alHora: (LocalTime?) -> Unit, alCerrar: () -> Unit) = Panel(alCerrar) {
    Row(horizontalArrangement = Arrangement.spacedBy(Espacio.m)) {
        Atajo("Hoy", fecha == hoy, Modifier.weight(1f)) { alFecha(hoy) }
        Atajo("Ayer", fecha == hoy.minusDays(1), Modifier.weight(1f)) { alFecha(hoy.minusDays(1)) }
    }
    Calendario(fecha, hoy, conPeso, alFecha) { d, elegido ->
        Box(Modifier.size(42.dp).then(when { elegido -> Modifier.background(degradado(), CircleShape); d.esHoy -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape); else -> Modifier }), contentAlignment = Alignment.Center) {
            val tinta = if (elegido) LocalColoresKiloTrazo.current.sobreTrazo else MaterialTheme.colorScheme.onSurface
            NumeroDia(d, if (d.futuro) LocalColoresKiloTrazo.current.textoSuave else tinta, fuerte = elegido)
            if (d.conPeso) Punto(tinta.takeIf { elegido } ?: MaterialTheme.colorScheme.primary, Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp))
        }
    }
    if (conPeso.isNotEmpty()) Row(Modifier.padding(horizontal = Espacio.s), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
        Punto(MaterialTheme.colorScheme.primary)
        Text("Ese día ya tiene un peso", style = MaterialTheme.typography.bodyMedium, color = LocalColoresKiloTrazo.current.textoSuave)
    }
    FilaHora(hora, alHora)
    BotonPrincipal("Listo", alPulsar = alCerrar)
}

@Composable
private fun Punto(color: Color, modifier: Modifier = Modifier) = Box(modifier.size(6.dp).background(color, CircleShape))

@Composable
private fun Atajo(texto: String, elegido: Boolean, modifier: Modifier, alPulsar: () -> Unit) = Box(
    modifier.heightIn(min = 48.dp).clip(CircleShape).then(if (elegido) Modifier.background(degradado()) else Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)).selectable(elegido, role = Role.RadioButton, onClick = alPulsar), contentAlignment = Alignment.Center,
) { Text(texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = if (elegido) LocalColoresKiloTrazo.current.sobreTrazo else MaterialTheme.colorScheme.onSurface) }

/** Un dato que se toca para cambiarlo: icono, nombre y lo que hay puesto. */
@Composable
fun FilaCampo(icono: ImageVector, nombre: String, valor: String, modifier: Modifier = Modifier, alPulsar: () -> Unit) = Row(
    modifier.fillMaxWidth().clickable(role = Role.Button, onClick = alPulsar).heightIn(min = 56.dp).padding(horizontal = Espacio.l, vertical = Espacio.s), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.m),
) {
    Icon(icono, null, tint = MaterialTheme.colorScheme.primary)
    Text(nombre, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    Text(valor, style = MaterialTheme.typography.bodyLarge, color = LocalColoresKiloTrazo.current.textoSuave, textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    Icon(Iconos.ChevronDer, null, Modifier.size(20.dp), tint = LocalColoresKiloTrazo.current.textoSuave)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilaHora(hora: LocalTime?, alCambiar: (LocalTime?) -> Unit) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    FilaCampo(Iconos.Hora, "Hora", hora?.let(::textoHora) ?: "Añadir", Modifier.clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainerHigh)) { abierto = true }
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
