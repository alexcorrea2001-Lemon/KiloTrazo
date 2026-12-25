package io.github.alexcorrea2001lemon.kilotrazo.ui.comun

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Aviso de «guardado» o «borrado»: la app dibuja un ✓ o una papelera encima de todo. */
object Hecho {
    data class Evento(val texto: String, val borrado: Boolean)
    private val _eventos = MutableSharedFlow<Evento>(extraBufferCapacity = 1)
    val eventos = _eventos.asSharedFlow()
    /** [borrado]: en vez del ✓, una papelera que se abre y se cierra. */
    fun avisar(texto: String, borrado: Boolean = false) { _eventos.tryEmit(Evento(texto, borrado)) }
}

/**
 * Un ✓ o una papelera que aparece con efecto muelle, se dibuja y se va (≈1 s). No tapa nada que se pueda tocar.
 * Con «Quitar animaciones», Compose hace las transiciones al instante.
 */
@Composable
fun CapaHecho() {
    var evento by remember { mutableStateOf<Hecho.Evento?>(null) }
    val escala = remember { Animatable(0.6f) }
    val trazo = remember { Animatable(0f) }
    val opacidad = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        Hecho.eventos.collect { e ->
            evento = e
            escala.snapTo(0.6f); trazo.snapTo(0f); opacidad.snapTo(1f)
            coroutineScope {
                listOf(
                    async { escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)) },
                    async { delay(80); trazo.animateTo(1f, tween(if (e.borrado) 620 else 320, easing = if (e.borrado) LinearEasing else FastOutSlowInEasing)) },
                ).awaitAll()
            }
            delay(260)
            opacidad.animateTo(0f, tween(200))
            evento = null
        }
    }
    val e = evento ?: return
    val fondo = MaterialTheme.colorScheme.primary
    val tinta = MaterialTheme.colorScheme.onPrimary
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(88.dp)
                .graphicsLayer { scaleX = escala.value; scaleY = escala.value; alpha = opacidad.value }
                .background(fondo, CircleShape)
                .semantics { contentDescription = e.texto; liveRegion = LiveRegionMode.Polite },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(44.dp)) { if (e.borrado) papelera(trazo.value, tinta) else marca(trazo.value, tinta) }
        }
    }
}

private fun DrawScope.marca(avance: Float, tinta: Color) {
    val w = size.width
    val camino = Path().apply { moveTo(w * 0.18f, w * 0.52f); lineTo(w * 0.42f, w * 0.75f); lineTo(w * 0.84f, w * 0.28f) }
    val medida = PathMeasure().apply { setPath(camino, false) }
    val parcial = Path()
    medida.getSegment(0f, medida.length * avance, parcial, true)
    drawPath(parcial, tinta, style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** La tapa se abre, cae un punto dentro y se cierra. */
private fun DrawScope.papelera(avance: Float, tinta: Color) {
    val w = size.width
    val trazo = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val abierta = when { avance < 0.25f -> avance / 0.25f; avance < 0.7f -> 1f; else -> 1f - (avance - 0.7f) / 0.3f }.coerceIn(0f, 1f)
    val caida = ((avance - 0.15f) / 0.5f).coerceIn(0f, 1f)
    drawPath(Path().apply { moveTo(w * 0.24f, w * 0.36f); lineTo(w * 0.31f, w * 0.9f); lineTo(w * 0.69f, w * 0.9f); lineTo(w * 0.76f, w * 0.36f) }, tinta, style = trazo)
    if (caida in 0.01f..0.99f) drawCircle(tinta, w * 0.09f, Offset(w * 0.47f, w * (-0.12f + caida * caida * 0.8f)))
    rotate(abierta * 38f, pivot = Offset(w * 0.86f, w * 0.27f)) {
        drawPath(Path().apply { moveTo(w * 0.14f, w * 0.27f); lineTo(w * 0.86f, w * 0.27f); moveTo(w * 0.38f, w * 0.27f); lineTo(w * 0.38f, w * 0.14f); lineTo(w * 0.62f, w * 0.14f); lineTo(w * 0.62f, w * 0.27f) }, tinta, style = trazo)
    }
}
