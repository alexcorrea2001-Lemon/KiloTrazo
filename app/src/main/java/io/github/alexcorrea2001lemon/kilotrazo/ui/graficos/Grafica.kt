package io.github.alexcorrea2001lemon.kilotrazo.ui.graficos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.eje
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.centesimasLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.centesimasPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.textoCentesimas
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.TIPO_PESO
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.etiquetasEje
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import kotlin.math.ceil
import java.time.temporal.ChronoUnit

/** Con más puntos que estos, solo la línea: si no, se amontonan. */
private const val MAX_MARCAS = 31

/** Lo mínimo que abarca el eje: 2 kg o 2 cm. */
private const val AMPLITUD_PESO = 2_000
private const val AMPLITUD_LONGITUD = 200

private data class Tintas(val linea: Color, val rejilla: Color, val texto: Color, val fondo: Color)

/**
 * Evolución de un solo dato. El eje se ajusta a los registros (no parte de cero) y la línea usa siempre el mismo color:
 * la app no opina sobre si sube o baja. Con [interactiva], tocar o deslizar enseña el valor exacto y su fecha.
 */
@Composable
fun Grafica(d: DatosGrafica, modifier: Modifier = Modifier, alto: Dp = 200.dp, interactiva: Boolean = true) {
    val suave = LocalColoresKiloTrazo.current.textoSuave
    if (d.tramos.isEmpty()) {
        Box(modifier.fillMaxWidth().height(alto).semantics { contentDescription = descripcion(d) }, contentAlignment = Alignment.Center) { Text("Sin registros", color = suave) }
        return
    }
    var elegido by remember(d) { mutableStateOf<Int?>(null) }
    val tintas = Tintas(MaterialTheme.colorScheme.primary, LocalColoresKiloTrazo.current.borde, suave, MaterialTheme.colorScheme.surfaceContainer)
    val medidor = rememberTextMeasurer()
    val estilo = MaterialTheme.typography.labelSmall
    val avance = remember { Animatable(0f) }
    LaunchedEffect(d.tramos, d.rango) { avance.snapTo(0f); avance.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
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
    Column(modifier.fillMaxWidth()) {
        if (interactiva) {
            // Siempre ocupa su línea: al tocar, la gráfica no se mueve.
            val t = elegido?.let(d.tramos::getOrNull)
            Text(
                t?.let(d::texto) ?: "Toca la gráfica para ver cada valor",
                style = MaterialTheme.typography.bodyMedium, fontWeight = if (t != null) FontWeight.SemiBold else null, color = if (t != null) Color.Unspecified else suave,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Spacer(
            Modifier.fillMaxWidth().height(alto).testTag("lienzo").semantics { contentDescription = descripcion(d) }.then(gestos)
                .drawWithCache {
                    val dibujo = preparar(d, tintas, medidor, estilo, zona)
                    onDrawBehind {
                        dibujo.fondo.forEach { it() }
                        clipRect(right = size.width * avance.value) { dibujo.linea(this) }
                        elegido?.let { dibujo.marca(this, it) }
                    }
                },
        )
    }
}

private class Zona {
    var izquierda = 0f
    var ancho = 1f
    fun aFraccion(x: Float) = ((x - izquierda) / ancho).coerceIn(0f, 1f)
}

private typealias Trazo = androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit

private class Dibujo(val fondo: List<Trazo>, val linea: Trazo, val marca: androidx.compose.ui.graphics.drawscope.DrawScope.(Int) -> Unit)

/** Mide y calcula una sola vez por tamaño; al animar o tocar solo se pinta. */
private fun CacheDrawScope.preparar(d: DatosGrafica, c: Tintas, medidor: TextMeasurer, estilo: TextStyle, zona: Zona): Dibujo {
    val f = d.formato
    fun centesimas(v: Int) = if (d.tipoId == TIPO_PESO) centesimasPeso(v, f.unidadPeso) else centesimasLongitud(v, f.unidadLongitud)
    val valores = d.tramos.map { centesimas(it.valor) }
    val marcas = eje(valores.min(), valores.max(), centesimas(if (d.tipoId == TIPO_PESO) AMPLITUD_PESO else AMPLITUD_LONGITUD))
    val letra = estilo.copy(color = c.texto)
    val textosY: List<TextLayoutResult> = if (f.oculto) emptyList() else marcas.map { medidor.measure(textoCentesimas(it), letra, softWrap = false) }

    val radio = 4.dp.toPx()
    val separacion = 6.dp.toPx()
    val izquierda = (textosY.maxOfOrNull { it.size.width } ?: 0) + separacion + radio
    val derecha = size.width - radio * 2
    val arriba = (textosY.firstOrNull()?.size?.height ?: 0) / 2f + radio
    val textosX = etiquetasEje(d.rango).map { (fecha, texto) ->
        ChronoUnit.DAYS.between(d.rango.start, fecha).toFloat() / ChronoUnit.DAYS.between(d.rango.start, d.rango.endInclusive).coerceAtLeast(1) to medidor.measure(texto, letra, softWrap = false)
    }
    val abajo = (size.height - textosX.maxOf { it.second.size.height } - separacion).coerceAtLeast(arriba + 1)
    zona.izquierda = izquierda
    zona.ancho = (derecha - izquierda).coerceAtLeast(1f)

    fun y(v: Long) = abajo - (v - marcas.first()) / (marcas.last() - marcas.first()).toFloat() * (abajo - arriba)
    val puntos = d.tramos.mapIndexed { i, t -> Offset(izquierda + posicionX(t, d.rango) * zona.ancho, y(valores[i])) }

    // Con la letra muy grande no caben todas las cifras: se saltan las que se pisarían.
    val entreMarcas = (abajo - arriba) / (marcas.size - 1)
    val salto = ceil((textosY.firstOrNull()?.size?.height ?: 0) / entreMarcas).toInt().coerceAtLeast(1)
    val fondo = mutableListOf<Trazo>()
    marcas.forEachIndexed { i, m ->
        fondo += { drawLine(c.rejilla, Offset(izquierda - radio, y(m)), Offset(size.width, y(m)), 1.dp.toPx()) }
        if (i % salto == 0) textosY.getOrNull(i)?.let { t -> fondo += { drawText(t, topLeft = Offset(izquierda - radio - separacion - t.size.width, y(m) - t.size.height / 2f)) } }
    }
    // Fechas: la primera y la última siempre; la del medio, solo si cabe.
    val colocadas = textosX.map { (x, t) -> (izquierda + x * zona.ancho - t.size.width / 2f).coerceIn(0f, (size.width - t.size.width).coerceAtLeast(0f)) to t }
    val caben = if (colocadas.size == 3 && (colocadas[0].fin() + separacion > colocadas[1].first || colocadas[1].fin() + separacion > colocadas[2].first)) listOf(colocadas[0], colocadas[2]) else colocadas
    caben.forEach { (x, t) -> fondo += { drawText(t, topLeft = Offset(x, size.height - t.size.height)) } }

    val seguida = Path()
    val discontinua = Path()
    puntos.zipWithNext().forEachIndexed { i, (a, b) ->
        val camino = if (hayHueco(d.tramos[i], d.tramos[i + 1])) discontinua else seguida
        if (camino === discontinua || i == 0 || hayHueco(d.tramos[i - 1], d.tramos[i])) camino.moveTo(a.x, a.y)
        camino.lineTo(b.x, b.y)
    }
    val grosor = 2.dp.toPx()
    val trazoSeguido = Stroke(grosor, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val trazoDiscontinuo = Stroke(grosor, cap = StrokeCap.Butt, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx())))
    val conMarcas = puntos.size <= MAX_MARCAS
    // Un registro rodeado de huecos no tendría línea que lo una: se marca siempre.
    val sueltos = puntos.indices.filter { i -> (i == 0 || hayHueco(d.tramos[i - 1], d.tramos[i])) && (i == puntos.lastIndex || hayHueco(d.tramos[i], d.tramos[i + 1])) }
    fun androidx.compose.ui.graphics.drawscope.DrawScope.punto(p: Offset, r: Float) {
        drawCircle(c.fondo, r + grosor, p)
        drawCircle(c.linea, r, p)
    }
    return Dibujo(
        fondo = fondo,
        linea = {
            drawPath(discontinua, c.linea, style = trazoDiscontinuo)
            drawPath(seguida, c.linea, style = trazoSeguido)
            if (conMarcas) puntos.forEach { punto(it, radio) } else { sueltos.forEach { punto(puntos[it], radio) }; punto(puntos.last(), radio) }
        },
        marca = { i ->
            puntos.getOrNull(i)?.let {
                drawLine(c.texto, Offset(it.x, arriba), Offset(it.x, abajo), 1.dp.toPx())
                punto(it, radio * 1.6f)
            }
        },
    )
}

private fun Pair<Float, TextLayoutResult>.fin() = first + second.size.width
