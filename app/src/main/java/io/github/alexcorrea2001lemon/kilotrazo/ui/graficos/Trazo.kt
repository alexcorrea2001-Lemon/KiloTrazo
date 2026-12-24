package io.github.alexcorrea2001lemon.kilotrazo.ui.graficos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Punto
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Tramo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.eje
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.centesimasPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.Trazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo

/**
 * El trazo de los iconos, dibujado con tus registros: una línea gruesa que llega hasta el último. Solo da una idea de la evolución;
 * los valores exactos están en Estadísticas. [previo]: el último registro de antes, para que la línea entre desde el borde.
 */
@Composable
fun Trazo(d: DatosGrafica, previo: Punto?, modifier: Modifier = Modifier) {
    val c = LocalColoresKiloTrazo.current
    val avance = remember { Animatable(0f) }
    LaunchedEffect(d.tramos, d.rango) { avance.snapTo(0f); avance.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    Box(
        modifier.fillMaxWidth().semantics { contentDescription = descripcion(d) }.drawWithCache {
            val tramos = listOfNotNull(previo?.let { Tramo(it.fecha, it.fecha, it.valor, 1) }) + d.tramos
            val valores = tramos.map { centesimasPeso(it.valor, d.formato.unidadPeso) }
            // La misma amplitud mínima que en la gráfica: una décima no parece un gran cambio.
            val marcas = eje(valores.min(), valores.max(), centesimasPeso(2_000, d.formato.unidadPeso))
            val grosor = 16.dp.toPx()
            val borde = 28.dp.toPx()
            // Sin registros anteriores, empieza en el primero y ocupa todo el ancho.
            val izquierda = if (previo == null) 40.dp.toPx() else 0f
            val rango = if (previo == null) d.tramos.first().desde..d.rango.endInclusive else d.rango
            val derecha = size.width - 40.dp.toPx()
            val alto = size.height - borde * 2
            val puntos = tramos.mapIndexed { i, t -> Offset(izquierda + posicionX(t, rango) * (derecha - izquierda), borde + (marcas.last() - valores[i]) / (marcas.last() - marcas.first()).toFloat() * alto) }
            val m = pendientes(puntos.map { it.x }, puntos.map { it.y })
            val seguido = Path()
            val hueco = Path()
            puntos.zipWithNext().forEachIndexed { i, (a, b) ->
                val camino = if (hayHueco(tramos[i], tramos[i + 1])) hueco else seguido
                if (camino === hueco || i == 0 || hayHueco(tramos[i - 1], tramos[i])) camino.moveTo(a.x, a.y)
                val h = (b.x - a.x) / 3
                camino.cubicTo(a.x + h, a.y + m[i] * h, b.x - h, b.y - m[i + 1] * h, b.x, b.y)
            }
            val tinta = Brush.horizontalGradient(listOf(c.trazoInicio, c.trazoFin), 0f, derecha)
            val sombra = lerp(c.cabecera, Color.Black, 0.35f)
            val fino = Stroke(5.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 12.dp.toPx())))
            val grueso = Stroke(grosor, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val exterior = Stroke(borde, cap = StrokeCap.Round, join = StrokeJoin.Round)
            // Un registro suelto entre dos huecos no tiene línea que lo enseñe.
            val sueltos = puntos.indices.filter { i -> (i == 0 || hayHueco(tramos[i - 1], tramos[i])) && (i == puntos.lastIndex || hayHueco(tramos[i], tramos[i + 1])) }
            onDrawBehind {
                clipRect(right = size.width * avance.value) {
                    drawPath(hueco, tinta, style = fino)
                    drawPath(seguido, sombra, style = exterior)
                    drawPath(seguido, tinta, style = grueso)
                    sueltos.forEach { drawCircle(tinta, grosor / 2, puntos[it]) }
                    drawCircle(tinta, grosor / 2, puntos.last())
                    drawCircle(c.cabecera, 4.5.dp.toPx(), puntos.last())
                }
            }
        },
    )
}
