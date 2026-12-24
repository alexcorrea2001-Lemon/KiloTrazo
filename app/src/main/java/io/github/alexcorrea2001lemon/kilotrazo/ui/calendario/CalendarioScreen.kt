package io.github.alexcorrea2001lemon.kilotrazo.ui.calendario

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.DiaUi
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.diasDe
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.nombreMes
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.AccionPanel
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Barra
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonOjo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.FilasEsqueleto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Panel
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.SelectorMes
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

private val DIAS = listOf("L", "M", "X", "J", "V", "S", "D")
private const val SEMANAS = 6
private val ORIGEN = YearMonth.of(1900, 1)
private fun paginaDe(m: YearMonth) = ChronoUnit.MONTHS.between(ORIGEN, m).toInt().coerceAtLeast(0)
private fun mesDe(pagina: Int): YearMonth = ORIGEN.plusMonths(pagina.toLong())

@Composable
fun CalendarioScreen(vm: CalendarioViewModel, relleno: PaddingValues, alPeso: (String?, LocalDate) -> Unit, alMedidas: (LocalDate) -> Unit, alDetalle: (String) -> Unit) {
    val u by vm.ui.collectAsStateWithLifecycle()
    LifecycleStartEffect(vm) { vm.alVolver(); onStopOrDispose {} }
    Column(Modifier.fillMaxSize().padding(bottom = relleno.calculateBottomPadding())) {
        Barra("Calendario") { BotonOjo() }
        if (u.cargando) FilasEsqueleto(modifier = Modifier.padding(horizontal = Espacio.l)) else Meses(u, vm::elegir)
    }
    u.elegido?.let { e ->
        // Se cierra antes de ir a otra pantalla: así el aviso con «Deshacer» no queda tapado al volver.
        fun ir(accion: () -> Unit) { vm.elegir(null); accion() }
        Panel({ vm.elegir(null) }) { PanelDia(e, { ir { alPeso(e.idPeso, e.fecha) } }, { ir { alMedidas(e.fecha) } }) { id -> ir { alDetalle(id) } } }
    }
}

@Composable
private fun ColumnScope.Meses(u: CalendarioUi, alElegir: (LocalDate) -> Unit) {
    val mesDeHoy = YearMonth.from(u.hoy)
    val paginador = rememberPagerState(paginaDe(mesDeHoy)) { paginaDe(mesDeHoy) + 1 }
    val alcance = rememberCoroutineScope()
    var saltando by rememberSaveable { mutableStateOf(false) }
    fun ir(m: YearMonth) { alcance.launch { paginaDe(m).let { if (kotlin.math.abs(it - paginador.currentPage) <= 1) paginador.animateScrollToPage(it) else paginador.scrollToPage(it) } } }
    val mes = mesDe(paginador.currentPage)
    Row(Modifier.fillMaxWidth().padding(horizontal = Espacio.xs), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { ir(mes.minusMonths(1)) }, enabled = paginador.currentPage > 0) { Icon(Iconos.ChevronIzq, "Mes anterior") }
        TextButton(onClick = { saltando = true }, modifier = Modifier.weight(1f)) {
            Text(nombreMes(mes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
        }
        IconButton(onClick = { ir(mes.plusMonths(1)) }, enabled = mes < mesDeHoy) { Icon(Iconos.ChevronDer, "Mes siguiente") }
        TextButton(onClick = { ir(mesDeHoy) }, enabled = mes != mesDeHoy) { Text("Hoy") }
    }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 88.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Espacio.l, vertical = Espacio.s).clearAndSetSemantics {}) {
            DIAS.forEach { Text(it, style = MaterialTheme.typography.labelMedium, color = LocalColoresKiloTrazo.current.textoSuave, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
        }
        HorizontalPager(paginador, Modifier.fillMaxWidth(), key = { it }, verticalAlignment = Alignment.Top) { pagina ->
            val semanas = remember(pagina, u.hoy, u.conPeso, u.conMedidas) { diasDe(mesDe(pagina), u.hoy, u.conPeso, u.conMedidas) }
            Column(Modifier.fillMaxWidth().padding(horizontal = Espacio.l), verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
                // Siempre seis filas: al cambiar de mes no se mueve lo de abajo.
                repeat(SEMANAS) { i ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Espacio.xs)) {
                        val semana = semanas.getOrNull(i) ?: List(7) { null }
                        semana.forEach { d -> if (d == null) Celda(Modifier.weight(1f)) {} else Dia(d, Modifier.weight(1f)) { alElegir(d.fecha) } }
                    }
                }
            }
        }
        Leyenda()
    }
    if (saltando) SelectorMes(mes, minOf(mesDeHoy, (u.conPeso + u.conMedidas).minOrNull()?.let(YearMonth::from) ?: mesDeHoy), u.hoy, { saltando = false }) { ir(it); saltando = false }
}

@Composable
private fun Celda(modifier: Modifier, contenido: @Composable ColumnScope.() -> Unit) =
    Column(modifier.heightIn(min = 56.dp).padding(vertical = Espacio.s), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Espacio.xs), content = contenido)

@Composable
private fun Dia(d: DiaUi, modifier: Modifier, alPulsar: () -> Unit) {
    val forma = MaterialTheme.shapes.small
    val color = when {
        d.futuro -> LocalColoresKiloTrazo.current.textoSuave.copy(alpha = 0.5f)
        d.esHoy -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Celda(
        modifier.clip(forma).then(if (d.esHoy) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, forma) else Modifier)
            .clickable(enabled = !d.futuro, role = Role.Button, onClick = alPulsar).semantics { contentDescription = d.descripcion },
    ) {
        Text("${d.fecha.dayOfMonth}", style = MaterialTheme.typography.bodyLarge, fontWeight = if (d.esHoy) FontWeight.Bold else null, color = color, modifier = Modifier.clearAndSetSemantics {})
        Row(Modifier.height(8.dp), horizontalArrangement = Arrangement.spacedBy(Espacio.xs), verticalAlignment = Alignment.CenterVertically) {
            if (d.conPeso) MarcaPeso()
            if (d.conMedidas) MarcaMedidas()
        }
    }
}

@Composable private fun MarcaPeso() = Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
@Composable private fun MarcaMedidas() = Box(Modifier.size(8.dp).border(1.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape))

@Composable
private fun Leyenda() = Row(
    Modifier.fillMaxWidth().padding(horizontal = Espacio.l, vertical = Espacio.m), horizontalArrangement = Arrangement.spacedBy(Espacio.s), verticalAlignment = Alignment.CenterVertically,
) {
    MarcaPeso()
    Text("Peso", style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.size(Espacio.s))
    MarcaMedidas()
    Text("Medidas", style = MaterialTheme.typography.bodyMedium)
}

@Composable
internal fun PanelDia(e: DiaElegido, alPeso: () -> Unit, alMedidas: () -> Unit, alDetalle: (String) -> Unit) {
    val suave = LocalColoresKiloTrazo.current.textoSuave
    Text(e.titulo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
    if (e.filas.isEmpty()) Text("No hay nada apuntado este día.", color = suave) else {
        Tarjeta(relleno = false) {
            e.filas.forEach { f ->
                Row(
                    Modifier.fillMaxWidth().clickable(onClickLabel = "Ver el detalle") { alDetalle(f.id) }.heightIn(min = 60.dp).padding(horizontal = Espacio.l, vertical = Espacio.s),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(f.nombre, style = MaterialTheme.typography.bodyLarge)
                        if (f.notas.isNotBlank()) Text(f.notas, style = MaterialTheme.typography.bodySmall, color = suave, maxLines = 2)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(f.valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (f.diferencia != null) Text(f.diferencia, style = MaterialTheme.typography.bodySmall, color = suave)
                    }
                }
            }
        }
    }
    Column {
        AccionPanel(Iconos.Peso, if (e.idPeso == null) "Apuntar peso" else "Corregir el peso", alPulsar = alPeso)
        AccionPanel(Iconos.Medida, "Apuntar medidas", alPulsar = alMedidas)
    }
}
