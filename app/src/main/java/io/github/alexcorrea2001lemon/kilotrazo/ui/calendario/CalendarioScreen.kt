package io.github.alexcorrea2001lemon.kilotrazo.ui.calendario

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.DiaUi
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonPrincipal
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Calendario
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.NumeroDia
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.NumeroGrande
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.PantallaTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.degradado
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import java.time.LocalDate

/** Arriba el mes, con el peso de cada día que lo tiene; debajo, el día elegido. */
@Composable
fun CalendarioScreen(vm: CalendarioViewModel, relleno: PaddingValues, alPeso: (String?, LocalDate) -> Unit, alDetalle: (String) -> Unit) {
    val u by vm.ui.collectAsStateWithLifecycle()
    LifecycleStartEffect(vm) { vm.alVolver(); onStopOrDispose {} }
    PantallaTrazo(
        relleno, conPanel = true,
        arriba = {
            if (u.cargando) Spacer(Modifier.height(400.dp))
            else Calendario(u.elegido.fecha, u.hoy, u.conPeso, 324.dp, vm::elegir, Modifier.padding(horizontal = Espacio.l).padding(top = Espacio.xs, bottom = Espacio.m), conHoy = true, estiloTitulo = MaterialTheme.typography.headlineMedium) { d, elegido -> Dia(d, elegido, u.valores[d.fecha]) }
        },
        abajo = { if (!u.cargando) ElDia(u.elegido, { alPeso(u.elegido.peso?.id, u.elegido.fecha) }) { u.elegido.peso?.let { alDetalle(it.id) } } },
    )
}

@Composable
private fun Dia(d: DiaUi, elegido: Boolean, valor: String?) {
    val forma = MaterialTheme.shapes.small
    val fondo = when {
        d.conPeso && elegido -> Modifier.background(degradado(), forma)
        d.conPeso -> Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest, forma)
        elegido -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, forma)
        else -> Modifier
    }
    val tinta = if (d.conPeso && elegido) LocalColoresKiloTrazo.current.sobreTrazo else MaterialTheme.colorScheme.onSurface
    Column(fondo.widthIn(min = 48.dp).heightIn(min = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        NumeroDia(d, tinta, fuerte = d.conPeso)
        if (valor != null) Text(valor, style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.sp), color = tinta, maxLines = 1, softWrap = false)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ElDia(e: DiaElegido, alPeso: () -> Unit, alDetalle: () -> Unit) {
    val suave = LocalColoresKiloTrazo.current.textoSuave
    val p = e.peso
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(e.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = suave, modifier = Modifier.weight(1f).semantics { heading(); liveRegion = LiveRegionMode.Polite })
        if (p != null) TextButton(onClick = alPeso) { Icon(Iconos.Lapiz, null, Modifier.padding(end = Espacio.s).size(20.dp)); Text("Corregir", style = MaterialTheme.typography.titleMedium) }
    }
    if (p == null) {
        Text("No apuntaste tu peso este día.", style = MaterialTheme.typography.bodyLarge, color = suave)
        BotonPrincipal("Apuntar el peso", alPulsar = alPeso)
        return
    }
    // Todo el día es un solo botón y TalkBack lo lee entero.
    Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClickLabel = "Ver el detalle", onClick = alDetalle)) {
        val (valor, unidad) = p.valor.split(" ").let { it.first() to it.getOrElse(1) { "" } }
        Row(Modifier.clearAndSetSemantics { contentDescription = p.valor }, verticalAlignment = Alignment.Bottom) {
            NumeroGrande(valor, LETRA_PESO, Modifier.weight(1f, fill = false))
            Text(" $unidad", style = MaterialTheme.typography.titleLarge, color = suave, modifier = Modifier.padding(bottom = Espacio.m))
        }
        FlowRow(Modifier.fillMaxWidth().padding(vertical = Espacio.s), horizontalArrangement = Arrangement.SpaceBetween) {
            if (p.diferencia != null && p.anterior != null) Text("${p.diferencia} desde el ${p.anterior}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(end = Espacio.l))
            val resto = listOfNotNull(p.imc?.let { "IMC $it" }, p.hora).joinToString(", ")
            if (resto.isNotEmpty()) Text(resto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Normal, color = suave)
        }
        if (p.notas.isNotBlank()) Text(p.notas, style = MaterialTheme.typography.bodyLarge)
    }
}

private const val LETRA_PESO = 80
