package io.github.alexcorrea2001lemon.kilotrazo.ui.comun

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.DiaUi
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.diasDe
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.rejilla
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.nombreMes
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlinx.coroutines.launch

private val DIAS = listOf("L", "M", "X", "J", "V", "S", "D")
internal val PRIMER_MES: YearMonth = YearMonth.of(1900, 1)
private fun paginaDe(m: YearMonth) = ChronoUnit.MONTHS.between(PRIMER_MES, m).toInt().coerceAtLeast(0)
private fun mesDe(pagina: Int): YearMonth = PRIMER_MES.plusMonths(pagina.toLong())
private const val LETRA_MAXIMA = 1.3f
private const val MAS_SEMANAS = 6
private val ALTO_SEMANA = 48.dp

/** Los días que no han llegado: más flojos, pero que se lean, también sobre el color del trazo. */
internal const val ALFA_FUTURO = 0.7f

/** El mes que se está viendo. No se pasa del de hoy. */
@Stable
class EstadoMes internal constructor(internal val paginador: PagerState) {
    val mes: YearMonth get() = mesDe(paginador.currentPage)
    /** Donde se ha parado después de deslizar. */
    val parado: YearMonth get() = mesDe(paginador.settledPage)
    /** Al que se está llegando: pulsar la flecha dos veces seguidas avanza dos meses. */
    val destino: YearMonth get() = mesDe(paginador.targetPage)
    /** Sin animación: para cuando los días no están a la vista. */
    suspend fun saltar(m: YearMonth) = paginador.scrollToPage(paginaDe(m))
    suspend fun ir(m: YearMonth) = paginaDe(m).let { if (abs(it - paginador.currentPage) <= 1) paginador.animateScrollToPage(it) else paginador.scrollToPage(it) }
}

@Composable
fun rememberEstadoMes(mes: YearMonth, hoy: LocalDate): EstadoMes {
    val paginador = rememberPagerState(paginaDe(mes)) { paginaDe(YearMonth.from(hoy)) + 1 }
    return remember(paginador) { EstadoMes(paginador) }
}

/** El nombre de lo que se ve, que se toca para saltar a otra época, y las flechas. */
@Composable
fun CabeceraCalendario(
    titulo: String, accion: String, alTocar: () -> Unit, que: String, alAnterior: (() -> Unit)?, alSiguiente: (() -> Unit)?, modifier: Modifier = Modifier,
    estilo: TextStyle = MaterialTheme.typography.titleLarge, extra: @Composable () -> Unit = {},
) = Row(modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.weight(1f)) {
        Row(
            Modifier.clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClickLabel = accion, onClick = alTocar).heightIn(min = 48.dp).padding(horizontal = Espacio.s),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.xs),
        ) {
            Text(titulo, style = estilo, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f, fill = false).semantics { heading() })
            Icon(Iconos.ChevronAbajo, null)
        }
    }
    extra()
    IconButton(onClick = { alAnterior?.invoke() }, enabled = alAnterior != null) { Icon(Iconos.ChevronIzq, "$que anterior") }
    IconButton(onClick = { alSiguiente?.invoke() }, enabled = alSiguiente != null) { Icon(Iconos.ChevronDer, "$que siguiente") }
}

/**
 * Los días de un mes, que se pasa con el dedo. [dia] dibuja cada uno en el sitio que le toca.
 * Ocupa las semanas que tenga el mes o, con [siempreIgual], las del más largo: así no se mueve lo de debajo.
 */
@Composable
fun DiasDelMes(estado: EstadoMes, elegido: LocalDate, hoy: LocalDate, conPeso: Set<LocalDate>, alElegir: (LocalDate) -> Unit, modifier: Modifier = Modifier, siempreIgual: Boolean = false, suave: Color = LocalColoresKiloTrazo.current.textoSuave, dia: @Composable (DiaUi, Boolean) -> Unit) {
    // Los números crecen hasta donde caben siete en una fila.
    val d = LocalDensity.current
    val letra = Density(d.density, d.fontScale.coerceAtMost(LETRA_MAXIMA))
    val semana = ALTO_SEMANA * letra.fontScale.coerceAtLeast(1f)
    val alto by animateDpAsState(semana * (if (siempreIgual) MAS_SEMANAS else rejilla(estado.mes).size), label = "semanas")
    CompositionLocalProvider(LocalDensity provides letra) {
        Column(modifier) {
            Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) { DIAS.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = suave, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) } }
            HorizontalPager(estado.paginador, Modifier.fillMaxWidth().height(alto), key = { it }, verticalAlignment = Alignment.Top) { pagina ->
                val semanas = remember(pagina, hoy, conPeso) { diasDe(mesDe(pagina), hoy, conPeso) }
                Column(Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true)) {
                    semanas.forEach { fila ->
                        Row(Modifier.fillMaxWidth().height(semana)) {
                            fila.forEach { x ->
                                if (x == null) Spacer(Modifier.weight(1f)) else Box(
                                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape).clickable(enabled = !x.futuro, role = Role.Button) { alElegir(x.fecha) }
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

/** Un calendario entero para elegir un día. Al tocar el mes se salta a cualquier otro, sin abrir otra ventana. */
@Composable
fun Calendario(elegido: LocalDate, hoy: LocalDate, conPeso: Set<LocalDate>, alElegir: (LocalDate) -> Unit, modifier: Modifier = Modifier, dia: @Composable (DiaUi, Boolean) -> Unit) {
    val estado = rememberEstadoMes(YearMonth.from(elegido), hoy)
    val mesDeHoy = YearMonth.from(hoy)
    val alcance = rememberCoroutineScope()
    var saltando by rememberSaveable { mutableStateOf(false) }
    // Si el día se elige desde fuera («Hoy», «Ayer»), se va a su mes.
    var visto by rememberSaveable { mutableLongStateOf(elegido.toEpochDay()) }
    LaunchedEffect(elegido) {
        if (visto == elegido.toEpochDay()) return@LaunchedEffect
        visto = elegido.toEpochDay()
        YearMonth.from(elegido).let { if (it != estado.mes) estado.ir(it) }
    }
    Column(modifier) {
        CabeceraCalendario(
            nombreMes(estado.mes), if (saltando) "Volver a los días" else "Ir a otro mes", { saltando = !saltando }, "Mes",
            if (estado.destino > PRIMER_MES) { { alcance.launch { estado.ir(estado.destino.minusMonths(1)) } } } else null,
            if (estado.mes < mesDeHoy) { { alcance.launch { estado.ir(minOf(estado.destino.plusMonths(1), mesDeHoy)) } } } else null,
        )
        Crossfade(saltando, label = "meses") { otroMes ->
            if (otroMes) MesesDelAnio(estado.mes, PRIMER_MES, hoy, Modifier.fillMaxWidth().padding(horizontal = Espacio.s)) { m -> saltando = false; alcance.launch { estado.saltar(m) } }
            else DiasDelMes(estado, elegido, hoy, conPeso, alElegir, siempreIgual = true, dia = dia)
        }
    }
}

/** El número del día: los que no han llegado, más flojos. */
@Composable
fun NumeroDia(d: DiaUi, color: Color, fuerte: Boolean = false) = Text(
    "${d.fecha.dayOfMonth}", style = MaterialTheme.typography.bodyLarge, fontWeight = if (fuerte || d.esHoy) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, softWrap = false,
    color = if (d.futuro) color.copy(alpha = ALFA_FUTURO) else color,
)
