package io.github.alexcorrea2001lemon.kilotrazo.ui.graficos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.TIPO_IMC
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.curva
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.diasDeHueco
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.eje
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.centesimasLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.centesimasPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.textosEje
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.TIPO_PESO
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.etiquetasEje
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.lasQueCaben
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import kotlin.math.ceil
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Lo mínimo que abarca el eje: 2 kg, 2 cm o 1 punto de IMC. */
private const val AMPLITUD_IMC = 1_000
private const val AMPLITUD_PESO = 2_000
private const val AMPLITUD_LONGITUD = 200

/** Las rayas de fondo: pocas, para que mande la línea. */
private const val TRAMOS_EJE = 3
private const val ALFA_RELLENO = 0.3f
/** Donde no se sabe qué pasó, la línea sigue, pero más tenue. */
private const val ALFA_HUECO = 0.4f
/** Con más puntos que estos, la línea es un poco más fina. */
private const val MUCHOS = 60

private data class Tintas(val inicio: Color, val fin: Color, val rejilla: Color, val texto: Color, val fondo: Color)

/**
 * Evolución de un solo dato. El eje se ajusta a los registros (no parte de cero) y la línea usa siempre el mismo color:
 * la app no opina sobre si sube o baja. Con [interactiva], tocar o deslizar enseña el valor exacto y su fecha.
 */
@Composable
fun Grafica(d: DatosGrafica, modifier: Modifier = Modifier, alto: Dp = 200.dp, interactiva: Boolean = true) {
    val c = LocalColoresKiloTrazo.current
    val suave = c.textoSuave
    if (d.tramos.isEmpty()) {
        Box(modifier.fillMaxWidth().height(alto).semantics { contentDescription = descripcion(d) }, contentAlignment = Alignment.Center) { Text("Sin registros", color = suave) }
        return
    }
    var elegido by remember(d) { mutableStateOf<Int?>(null) }
    val tintas = Tintas(c.lineaInicio, c.lineaFin, c.rejilla, suave, MaterialTheme.colorScheme.background)
    val medidor = rememberTextMeasurer()
    val estilo = MaterialTheme.typography.bodySmall
    val avance = remember { Animatable(0f) }
    LaunchedEffect(d.tramos, d.rango) { avance.snapTo(0f); avance.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    // Lo que se ha medido al dibujar: hace falta para saber qué punto se toca.
    val zona = remember { Zona() }
    val gestos = if (!interactiva) Modifier else Modifier
        .pointerInput(d) { detectTapGestures { elegido = tramoCercano(zona.aFraccion(it.x), d) } }
        // Solo en horizontal: deslizar hacia arriba o abajo sigue moviendo la pantalla.
        .pointerInput(d) { detectHorizontalDragGestures { cambio, _ -> elegido = tramoCercano(zona.aFraccion(cambio.position.x), d); cambio.consume() } }
        .semantics {
            fun mover(pasos: Int): Boolean {
                elegido = ((elegido ?: if (pasos > 0) -1 else d.tramos.size) + pasos).coerceIn(d.tramos.indices)
                return true
            }
            customActions = listOf(CustomAccessibilityAction("Valor siguiente") { mover(1) }, CustomAccessibilityAction("Valor anterior") { mover(-1) })
        }
    Box(modifier.fillMaxWidth()) {
        Spacer(
            Modifier.fillMaxWidth().height(alto).testTag("lienzo").semantics { contentDescription = descripcion(d) }.then(gestos)
                .drawWithCache {
                    val dibujo = preparar(d, tintas, medidor, estilo, zona, sitioTexto = if (interactiva) ALTO_ELEGIDO.toPx() else 0f)
                    onDrawBehind {
                        dibujo.fondo.forEach { it() }
                        clipRect(right = size.width * avance.value) { dibujo.linea(this) }
                        val i = elegido
                        if (i != null) dibujo.marca(this, i) else if (avance.value == 1f) dibujo.ultimo(this)
                    }
                },
        )
        // El valor que se toca, encima de su punto y sin mover nada.
        val t = elegido?.let(d.tramos::getOrNull)
        Box(Modifier.align(BiasAlignment((t?.let { posicionX(it, d.rango) } ?: 0f) * 2 - 1, -1f)).semantics { liveRegion = LiveRegionMode.Polite }) {
            if (t != null) Text(
                d.texto(t), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape).padding(horizontal = Espacio.m, vertical = Espacio.xs),
            )
        }
    }
}

private val ALTO_ELEGIDO = 30.dp

private class Zona {
    var izquierda = 0f
    var ancho = 1f
    fun aFraccion(x: Float) = ((x - izquierda) / ancho).coerceIn(0f, 1f)
}

private typealias Trazo = DrawScope.() -> Unit

private class Dibujo(val fondo: List<Trazo>, val linea: Trazo, val ultimo: Trazo, val marca: DrawScope.(Int) -> Unit)

/** Mide y calcula una sola vez por tamaño; al animar o tocar solo se pinta. */
private fun CacheDrawScope.preparar(d: DatosGrafica, c: Tintas, medidor: TextMeasurer, estilo: TextStyle, zona: Zona, sitioTexto: Float): Dibujo {
    val f = d.formato
    fun centesimas(v: Int) = when (d.tipoId) { TIPO_PESO -> centesimasPeso(v, f.unidadPeso); TIPO_IMC -> (v + 5L) / 10; else -> centesimasLongitud(v, f.unidadLongitud) }
    val valores = d.tramos.map { centesimas(it.valor) }
    val marcas = eje(valores.min(), valores.max(), centesimas(when (d.tipoId) { TIPO_PESO -> AMPLITUD_PESO; TIPO_IMC -> AMPLITUD_IMC; else -> AMPLITUD_LONGITUD }), TRAMOS_EJE)
    val letra = estilo.copy(color = c.texto)
    val textosY: List<TextLayoutResult> = if (f.oculto) emptyList() else textosEje(marcas).map { medidor.measure(it, letra, softWrap = false) }
    val etiquetas = etiquetasEje(d.rango).map { (fecha, texto) ->
        ChronoUnit.DAYS.between(d.rango.start, fecha).toFloat() / ChronoUnit.DAYS.between(d.rango.start, d.rango.endInclusive).coerceAtLeast(1) to medidor.measure(texto, letra, softWrap = false)
    }

    val radio = 7.dp.toPx()
    val separacion = 6.dp.toPx()
    // Las cifras van a la derecha, encima de su raya, y la línea se queda antes de ellas.
    val derecha = (size.width - maxOf((textosY.maxOfOrNull { it.size.width } ?: 0) + separacion, radio)).coerceAtLeast(radio + 1)
    val altoCifra = (textosY.firstOrNull()?.size?.height ?: 0).toFloat()
    val arriba = sitioTexto + maxOf(altoCifra, radio)
    val abajo = (size.height - etiquetas.maxOf { it.second.size.height } - separacion * 1.5f).coerceAtLeast(arriba + 1)
    zona.izquierda = radio / 2
    zona.ancho = (derecha - radio - zona.izquierda).coerceAtLeast(1f)

    fun y(v: Long) = abajo - (v - marcas.first()) / (marcas.last() - marcas.first()).toFloat() * (abajo - arriba)
    val puntos = d.tramos.mapIndexed { i, t -> Offset(zona.izquierda + posicionX(t, d.rango) * zona.ancho, y(valores[i])) }

    // Con la letra muy grande no caben todas las cifras: se saltan las que se pisarían.
    val salto = ceil(altoCifra / ((abajo - arriba) / (marcas.size - 1))).toInt().coerceAtLeast(1)
    val fondo = mutableListOf<Trazo>()
    marcas.forEachIndexed { i, m ->
        fondo += { drawLine(c.rejilla, Offset(0f, y(m)), Offset(size.width, y(m)), 1.dp.toPx()) }
        if (i % salto == 0) textosY.getOrNull(i)?.let { t -> fondo += { drawText(t, topLeft = Offset(size.width - t.size.width, y(m) - t.size.height)) } }
    }
    val colocadas = etiquetas.map { (x, t) ->
        // Un mes o un año se escribe donde empieza; un día suelto, centrado en él.
        val centrado = if (d.rango.dias() <= DIAS_CENTRADOS) t.size.width / 2f else 0f
        (zona.izquierda + x * zona.ancho - centrado).coerceIn(0f, (size.width - t.size.width).coerceAtLeast(0f)) to t
    }
    lasQueCaben(colocadas.map { (x, t) -> x to x + t.size.width }, separacion).forEach { i -> colocadas[i].let { (x, t) -> fondo += { drawText(t, topLeft = Offset(x, size.height - t.size.height)) } } }

    val margen = diasDeHueco(d.tramos)
    val seguida = Path()
    val tenue = Path()
    val relleno = Path().apply { moveTo(puntos.first().x, abajo); lineTo(puntos.first().x, puntos.first().y) }
    var antes: Path? = null
    curva(puntos.map { it.x to it.y }).forEachIndexed { i, a ->
        val camino = if (ChronoUnit.DAYS.between(d.tramos[i].hasta, d.tramos[i + 1].desde) > margen) tenue else seguida
        if (camino !== antes) camino.moveTo(puntos[i].x, puntos[i].y)
        antes = camino
        listOf(camino, relleno).forEach { it.cubicTo(a.x1, a.y1, a.x2, a.y2, a.x, a.y) }
    }
    relleno.lineTo(puntos.last().x, abajo); relleno.close()
    val tinta = Brush.horizontalGradient(listOf(c.inicio, c.fin), zona.izquierda, derecha)
    val sombra = Brush.verticalGradient(listOf(c.inicio.copy(alpha = ALFA_RELLENO), c.inicio.copy(alpha = 0f)), puntos.minOf { it.y }, abajo)
    val trazo = Stroke((if (puntos.size > MUCHOS) 2.dp else 3.dp).toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun DrawScope.punto(p: Offset) { drawCircle(c.fondo, radio + 2.dp.toPx(), p); drawCircle(tinta, radio, p); drawCircle(Color.White, radio - 3.dp.toPx(), p) }
    return Dibujo(
        fondo = fondo,
        linea = {
            drawPath(relleno, sombra)
            drawPath(tenue, tinta, ALFA_HUECO, trazo)
            drawPath(seguida, tinta, style = trazo)
        },
        ultimo = { punto(puntos.last()) },
        marca = { i ->
            puntos.getOrNull(i)?.let {
                drawLine(c.texto, Offset(it.x, sitioTexto), Offset(it.x, abajo), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx())))
                punto(it)
            }
        },
    )
}

private const val DIAS_CENTRADOS = 45L
private fun ClosedRange<LocalDate>.dias() = ChronoUnit.DAYS.between(start, endInclusive)
