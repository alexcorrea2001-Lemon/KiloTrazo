package io.github.alexcorrea2001lemon.kilotrazo.ui.comun

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.textoDecimas
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

private val PASO_NORMAL = 25.dp
private val PASO_MINIMO = 7.dp
/** Con las rayas más juntas que esto, solo caben las cifras enteras. */
private val PASO_CON_MEDIAS = 17.dp
private const val VUELTA = 9f

/**
 * La cinta de apuntar, quieta y vertical: señala [valor] y marca los [vecinos]. Todo en décimas de la unidad.
 * [alturaAguja] dice a qué altura de la ventana va la aguja. Con [valor] null no lleva cifras ni marcas: no se sabría si es el peso de verdad.
 * Es un dibujo: lo que enseña está escrito al lado, así que TalkBack no la lee.
 */
@Composable
fun CintaFija(valor: Float?, vecinos: List<Float>, alturaAguja: () -> Float, modifier: Modifier = Modifier) {
    val c = LocalColoresKiloTrazo.current
    val fondo = MaterialTheme.colorScheme.background
    val medidor = rememberTextMeasurer(cacheSize = 24)
    val grande = MaterialTheme.typography.headlineSmall.copy(color = c.sobreTrazo, fontWeight = FontWeight.SemiBold)
    val pequena = MaterialTheme.typography.bodyLarge.copy(color = c.sobreTrazo, fontWeight = FontWeight.SemiBold)
    var arriba by remember { mutableFloatStateOf(0f) }
    // Al entrar, la cinta corre un poco y se para en el peso.
    val vuelta = remember { Animatable(VUELTA) }
    LaunchedEffect(Unit) { vuelta.animateTo(0f, tween(650, easing = FastOutSlowInEasing)) }
    Canvas(modifier.onPlaced { arriba = it.positionInRoot().y }.clearAndSetSemantics {}) {
        val bola = 13.dp.toPx()
        val margen = bola * 1.4f
        val ancho = size.width - margen
        val centro = (alturaAguja() - arriba).let { if (it.isNaN()) size.height / 2 else it }.coerceIn(bola, size.height - bola)
        val p = (valor ?: 0f) + vuelta.value
        // Más juntas las rayas si hace falta para que se vean los vecinos, hasta un límite.
        val lejos = vecinos.takeIf { valor != null }.orEmpty().maxOfOrNull { abs(it - (valor ?: 0f)) } ?: 0f
        val sitio = minOf(centro, size.height - centro) - bola
        val paso = (if (lejos > 0f) sitio / lejos else Float.MAX_VALUE).coerceIn(PASO_MINIMO.toPx(), PASO_NORMAL.toPx())
        drawRect(Brush.verticalGradient(listOf(c.trazoInicio, c.trazoFin)), Offset(margen, 0f), Size(ancho, size.height))
        fun y(d: Float) = centro - (d - p) * paso
        clipRect {
            for (i in floor(p - (size.height - centro) / paso).toInt() - 1..ceil(p + centro / paso).toInt() + 1) {
                val yy = y(i.toFloat())
                val entera = i % 10 == 0
                val media = i % 5 == 0
                drawLine(c.sobreTrazo, Offset(margen, yy), Offset(margen + ancho * (if (entera) 0.4f else if (media) 0.29f else 0.18f), yy), (if (entera) 3.dp else 1.7.dp).toPx())
                if (valor == null || i < 0 || !(entera || (media && paso >= PASO_CON_MEDIAS.toPx()))) continue
                val t = medidor.measure(if (entera) "${i / 10}" else textoDecimas(i), if (entera) grande else pequena, softWrap = false, maxLines = 1)
                if (t.size.width < ancho * 0.6f) drawText(t, topLeft = Offset(size.width - t.size.width - 10.dp.toPx(), yy - t.size.height / 2f))
            }
        }
        if (valor != null) vecinos.map(::y).filter { it in 0f..size.height }.forEach { drawCircle(c.marcador, 7.dp.toPx(), Offset(margen, it)); drawCircle(fondo, 4.5.dp.toPx(), Offset(margen, it)) }
        // Un borde del color de las rayas: una aguja clara sobre una cinta clara también se ve.
        val punta = margen + ancho * 0.52f
        drawLine(c.sobreTrazo, Offset(margen, centro), Offset(punta, centro), 9.dp.toPx(), StrokeCap.Round)
        drawLine(c.marcador, Offset(bola, centro), Offset(punta, centro), 6.dp.toPx(), StrokeCap.Round)
        drawCircle(c.marcador, bola, Offset(bola, centro))
    }
}
