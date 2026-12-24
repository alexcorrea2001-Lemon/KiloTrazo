package io.github.alexcorrea2001lemon.kilotrazo.ui.calendario

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.DiaUi
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.diasDe
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.nombreMes
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BarraCabecera
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonPrincipal
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.PantallaTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.SelectorMes
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import kotlin.math.abs
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

private val DIAS = listOf("L", "M", "X", "J", "V", "S", "D")
private const val SEMANAS = 6
private val ORIGEN = YearMonth.of(1900, 1)
private fun paginaDe(m: YearMonth) = ChronoUnit.MONTHS.between(ORIGEN, m).toInt().coerceAtLeast(0)
private fun mesDe(pagina: Int): YearMonth = ORIGEN.plusMonths(pagina.toLong())

/** Arriba el mes, con un círculo en los días con peso; debajo, el día elegido. */
@Composable
fun CalendarioScreen(vm: CalendarioViewModel, relleno: PaddingValues, alPeso: (String?, LocalDate) -> Unit, alDetalle: (String) -> Unit) {
    val u by vm.ui.collectAsStateWithLifecycle()
    LifecycleStartEffect(vm) { vm.alVolver(); onStopOrDispose {} }
    PantallaTrazo(
        relleno,
        cabecera = { if (u.cargando) Spacer(Modifier.height(400.dp)) else Meses(u, vm::elegir) },
        hoja = { if (!u.cargando) DiaDebajo(u.elegido, { alPeso(u.elegido.peso?.id, u.elegido.fecha) }) { u.elegido.peso?.let { alDetalle(it.id) } } },
    )
}

@Composable
private fun ColumnScope.Meses(u: CalendarioUi, alElegir: (LocalDate) -> Unit) {
    val c = LocalColoresKiloTrazo.current
    val mesDeHoy = YearMonth.from(u.hoy)
    val paginador = rememberPagerState(paginaDe(YearMonth.from(u.elegido.fecha))) { paginaDe(mesDeHoy) + 1 }
    val alcance = rememberCoroutineScope()
    var saltando by rememberSaveable { mutableStateOf(false) }
    fun ir(m: YearMonth) { alcance.launch { paginaDe(m).let { if (abs(it - paginador.currentPage) <= 1) paginador.animateScrollToPage(it) else paginador.scrollToPage(it) } } }
    val mes = mesDe(paginador.currentPage)
    BarraCabecera({
        Text(
            nombreMes(mes), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f).clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClickLabel = "Ir a otro mes") { saltando = true }.padding(vertical = Espacio.s).semantics { heading() },
        )
    }) {
        if (mes != mesDeHoy) TextButton(onClick = { ir(mesDeHoy); alElegir(u.hoy) }, colors = ButtonDefaults.textButtonColors(contentColor = c.sobreCabecera)) { Text("Hoy") }
        val flechas = IconButtonDefaults.iconButtonColors(disabledContentColor = c.cabeceraSuave.copy(alpha = 0.5f))
        IconButton(onClick = { ir(mesDe(paginador.targetPage).minusMonths(1)) }, enabled = paginador.targetPage > 0, colors = flechas) { Icon(Iconos.ChevronIzq, "Mes anterior") }
        IconButton(onClick = { ir(minOf(mesDe(paginador.targetPage).plusMonths(1), mesDeHoy)) }, enabled = mes < mesDeHoy, colors = flechas) { Icon(Iconos.ChevronDer, "Mes siguiente") }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = Espacio.l, vertical = Espacio.s).clearAndSetSemantics {}) {
        DIAS.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = c.cabeceraSuave, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
    }
    HorizontalPager(paginador, Modifier.fillMaxWidth(), key = { it }, verticalAlignment = Alignment.Top) { pagina ->
        val semanas = remember(pagina, u.hoy, u.conPeso) { diasDe(mesDe(pagina), u.hoy, u.conPeso) }
        Column(Modifier.fillMaxWidth().padding(horizontal = Espacio.l)) {
            // Siempre seis filas: al cambiar de mes no se mueve lo de abajo.
            repeat(SEMANAS) { i ->
                Row(Modifier.fillMaxWidth()) {
                    (semanas.getOrNull(i) ?: List(7) { null }).forEach { d ->
                        if (d == null) Spacer(Modifier.weight(1f).height(48.dp)) else Dia(d, d.fecha == u.elegido.fecha, Modifier.weight(1f)) { alElegir(d.fecha) }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(Espacio.m))
    if (saltando) SelectorMes(mes, ORIGEN, u.hoy, { saltando = false }) { ir(it); saltando = false }
}

@Composable
private fun Dia(d: DiaUi, elegido: Boolean, modifier: Modifier, alPulsar: () -> Unit) {
    val c = LocalColoresKiloTrazo.current
    val tinta = when { d.conPeso -> c.sobreTrazo; d.futuro -> c.cabeceraSuave.copy(alpha = 0.55f); else -> c.sobreCabecera }
    Box(
        modifier.heightIn(min = 48.dp).clip(CircleShape).clickable(enabled = !d.futuro, role = Role.Button, onClick = alPulsar).semantics { contentDescription = d.descripcion; selected = elegido },
        contentAlignment = Alignment.Center,
    ) {
        // El aro del elegido va separado del círculo, para que se vea también sobre un día con peso.
        Box(
            Modifier.size(46.dp).then(if (elegido) Modifier.border(2.dp, c.sobreCabecera, CircleShape) else Modifier).padding(4.dp)
                .then(if (d.conPeso) Modifier.background(c.accion, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "${d.fecha.dayOfMonth}", style = MaterialTheme.typography.bodyLarge, fontWeight = if (d.conPeso || d.esHoy) FontWeight.SemiBold else null, color = tinta, maxLines = 1, softWrap = false,
                textDecoration = if (d.esHoy) TextDecoration.Underline else null, modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

@Composable
private fun DiaDebajo(e: DiaElegido, alPeso: () -> Unit, alDetalle: () -> Unit) {
    Text(e.titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite })
    val p = e.peso
    if (p == null) Text("No apuntaste tu peso este día.", style = MaterialTheme.typography.bodyLarge, color = LocalColoresKiloTrazo.current.textoSuave) else {
        Column(Modifier.clickable(onClickLabel = "Ver el detalle", onClick = alDetalle)) {
            Linea("Peso", p.valor)
            if (p.diferencia != null && p.anterior != null) Linea("Desde el ${p.anterior}", p.diferencia)
            if (p.imc != null) Linea("IMC", p.imc)
            if (p.hora != null) Linea("Hora", p.hora)
            if (p.notas.isNotBlank()) Text(p.notas, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = Espacio.m))
        }
    }
    BotonPrincipal(if (p == null) "Apuntar el peso" else "Corregir el peso", alPulsar = alPeso)
}

@Composable
private fun Linea(nombre: String, valor: String) {
    HorizontalDivider(color = LocalColoresKiloTrazo.current.borde)
    // Sin agrupar: todo el día es un solo botón y TalkBack lo lee entero.
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(nombre, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}
