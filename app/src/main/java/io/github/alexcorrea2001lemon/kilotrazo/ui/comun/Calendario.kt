package io.github.alexcorrea2001lemon.kilotrazo.ui.comun

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.DiaUi
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.diasDe
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.nombreMes
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import kotlin.math.abs
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

private val DIAS = listOf("L", "M", "X", "J", "V", "S", "D")
private val ORIGEN = YearMonth.of(1900, 1)
private fun paginaDe(m: YearMonth) = ChronoUnit.MONTHS.between(ORIGEN, m).toInt().coerceAtLeast(0)
private fun mesDe(pagina: Int): YearMonth = ORIGEN.plusMonths(pagina.toLong())
private const val LETRA_MAXIMA = 1.3f

/**
 * Un mes, que se pasa con el dedo o con las flechas. Al tocar su nombre se salta a cualquier otro, sin abrir otra ventana.
 * [alto] es el de todas las semanas juntas: un mes de cinco y otro de seis ocupan lo mismo y lo de debajo no se mueve.
 * [dia] dibuja cada día en el sitio que le toca.
 */
@Composable
fun Calendario(elegido: LocalDate, hoy: LocalDate, conPeso: Set<LocalDate>, alto: Dp, alElegir: (LocalDate) -> Unit, modifier: Modifier = Modifier, conHoy: Boolean = false, estiloTitulo: TextStyle = MaterialTheme.typography.titleLarge, dia: @Composable (DiaUi, Boolean) -> Unit) {
    val suave = LocalColoresKiloTrazo.current.textoSuave
    val mesDeHoy = YearMonth.from(hoy)
    val paginador = rememberPagerState(paginaDe(YearMonth.from(elegido))) { paginaDe(mesDeHoy) + 1 }
    val alcance = rememberCoroutineScope()
    var saltando by rememberSaveable { mutableStateOf(false) }
    suspend fun ir(m: YearMonth) = paginaDe(m).let { if (abs(it - paginador.currentPage) <= 1) paginador.animateScrollToPage(it) else paginador.scrollToPage(it) }
    // Si el día se elige desde fuera («Hoy», «Ayer»), se va a su mes.
    var visto by rememberSaveable { mutableLongStateOf(elegido.toEpochDay()) }
    LaunchedEffect(elegido) {
        if (visto == elegido.toEpochDay()) return@LaunchedEffect
        visto = elegido.toEpochDay()
        YearMonth.from(elegido).let { if (it != mesDe(paginador.currentPage)) ir(it) }
    }
    val mes = mesDe(paginador.currentPage)
    // Los números del calendario crecen hasta donde caben siete en una fila.
    val d = LocalDensity.current
    val letra = Density(d.density, d.fontScale.coerceAtMost(LETRA_MAXIMA))
    val altoSemanas = alto * letra.fontScale.coerceAtLeast(1f)
    Column(modifier) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                Row(
                    Modifier.clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClickLabel = if (saltando) "Volver a los días" else "Ir a otro mes") { saltando = !saltando }.heightIn(min = 48.dp).padding(horizontal = Espacio.s),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.xs),
                ) {
                    Text(nombreMes(mes), style = estiloTitulo, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f, fill = false).semantics { heading() })
                    Icon(Iconos.ChevronAbajo, null, tint = suave)
                }
            }
            if (conHoy && mes != mesDeHoy) TextButton(onClick = { alcance.launch { ir(mesDeHoy) }; alElegir(hoy) }) { Text("Hoy") }
            IconButton(onClick = { alcance.launch { ir(mesDe(paginador.targetPage).minusMonths(1)) } }, enabled = paginador.targetPage > 0) { Icon(Iconos.ChevronIzq, "Mes anterior") }
            IconButton(onClick = { alcance.launch { ir(minOf(mesDe(paginador.targetPage).plusMonths(1), mesDeHoy)) } }, enabled = mes < mesDeHoy) { Icon(Iconos.ChevronDer, "Mes siguiente") }
        }
        Crossfade(saltando, label = "meses") { otroMes ->
            if (otroMes) MesesDelAnio(mes, ORIGEN, hoy, Modifier.fillMaxWidth().padding(horizontal = Espacio.s).heightIn(min = altoSemanas + 28.dp)) { m -> saltando = false; alcance.launch { ir(m) } }
            else CompositionLocalProvider(LocalDensity provides letra) {
                Column {
                    Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) { DIAS.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = suave, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) } }
                    HorizontalPager(paginador, Modifier.fillMaxWidth().height(altoSemanas), key = { it }, verticalAlignment = Alignment.Top) { pagina ->
                        val semanas = remember(pagina, hoy, conPeso) { diasDe(mesDe(pagina), hoy, conPeso) }
                        Column(Modifier.fillMaxSize()) {
                            semanas.forEach { semana ->
                                Row(Modifier.fillMaxWidth().weight(1f)) {
                                    semana.forEach { x ->
                                        if (x == null) Spacer(Modifier.weight(1f)) else Box(
                                            Modifier.weight(1f).fillMaxHeight().clip(MaterialTheme.shapes.small).clickable(enabled = !x.futuro, role = Role.Button) { alElegir(x.fecha) }
                                                .semantics { contentDescription = x.descripcion; selected = x.fecha == elegido },
                                            contentAlignment = Alignment.Center,
                                        ) { Box(Modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) { dia(x, x.fecha == elegido) } }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** El número del día: hoy, subrayado; los que no han llegado, apagados. */
@Composable
fun NumeroDia(d: DiaUi, color: Color = Color.Unspecified, fuerte: Boolean = false) = Text(
    "${d.fecha.dayOfMonth}", style = MaterialTheme.typography.bodyLarge, fontWeight = if (fuerte || d.esHoy) FontWeight.SemiBold else null, maxLines = 1, softWrap = false,
    color = if (d.futuro) LocalColoresKiloTrazo.current.textoSuave.copy(alpha = 0.55f) else color, textDecoration = if (d.esHoy) TextDecoration.Underline else null,
)
