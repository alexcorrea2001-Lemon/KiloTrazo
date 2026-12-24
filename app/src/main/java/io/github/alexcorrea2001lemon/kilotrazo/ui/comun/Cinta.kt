package io.github.alexcorrea2001lemon.kilotrazo.ui.comun

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Cinta
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalPreferenciasUi
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val FRENADA = exponentialDecay<Float>(frictionMultiplier = 1.6f)

/** Para pararla desde fuera: al pulsar un botón manda el botón, no la inercia que quedara. */
@Stable
class EstadoCinta {
    /** Con el dedo o por inercia: entonces manda la cinta y no la posición que le dan. */
    internal var moviendo by mutableStateOf(false)
    internal var movimiento: Job? = null
    fun parar() { movimiento?.cancel(); moviendo = false }
}

/**
 * Cinta métrica que se desliza con el dedo y se para en una marca. [posicion] y [limites] van en pasos (una décima de kilo, un centímetro…).
 * Horizontal, crece hacia la derecha; [vertical], hacia arriba. [etiqueta] da el número de las marcas largas; null no escribe nada.
 * Para TalkBack es un control deslizante que avanza de paso en paso.
 */
@Composable
fun Cinta(
    posicion: Float, limites: IntRange, etiqueta: (Int) -> String?, nombre: String, valor: String, alMover: (Int) -> Unit,
    modifier: Modifier = Modifier, vertical: Boolean = false, activa: Boolean = true, larga: Int = 10, media: Int = 5, paso: Dp = 15.dp,
    estado: EstadoCinta = remember { EstadoCinta() },
) {
    val c = LocalColoresKiloTrazo.current
    val alcance = rememberCoroutineScope()
    val avisar by rememberUpdatedState(alMover)
    val vista = LocalView.current
    val vibrar by rememberUpdatedState(LocalPreferenciasUi.current.vibracion)
    val pasoPx = with(LocalDensity.current) { paso.toPx() }
    val medidor = rememberTextMeasurer(cacheSize = 24)
    val letra = MaterialTheme.typography.headlineMedium.copy(color = c.sobreTrazo, fontWeight = FontWeight.SemiBold)
    var p by remember { mutableFloatStateOf(posicion) }
    var ultimo by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(posicion, estado.moviendo, activa) {
        if (!activa) estado.parar()
        if (!estado.moviendo && abs(p - posicion) > 0.001f) animate(p, posicion, animationSpec = spring(stiffness = 600f)) { v, _ -> p = v }
    }
    fun mover(a: Float) {
        p = a.coerceIn(limites.first.toFloat(), limites.last.toFloat())
        val entero = p.roundToInt()
        if (entero != ultimo) {
            ultimo = entero
            if (vibrar) vista.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            avisar(entero)
        }
    }
    val sentido = if (vertical) 1f else -1f
    val arrastre = rememberDraggableState { d -> mover(p + sentido * d / pasoPx) }
    Canvas(
        modifier
            .draggable(
                arrastre, if (vertical) Orientation.Vertical else Orientation.Horizontal, enabled = activa, startDragImmediately = estado.moviendo,
                onDragStarted = { estado.movimiento?.cancel(); ultimo = null; estado.moviendo = true },
                onDragStopped = { velocidad ->
                    estado.movimiento = alcance.launch {
                        // Con «Quitar animaciones» se queda donde se soltó: saltar al final de la inercia despista.
                        if (coroutineContext[MotionDurationScale]?.scaleFactor != 0f) AnimationState(p, sentido * velocidad / pasoPx).animateDecay(FRENADA) { mover(value) }
                        animate(p, p.roundToInt().toFloat()) { v, _ -> p = v }
                        estado.moviendo = false
                    }
                },
            )
            .semantics {
                contentDescription = nombre
                stateDescription = valor
                if (activa) {
                    progressBarRangeInfo = ProgressBarRangeInfo(posicion.coerceIn(limites.first.toFloat(), limites.last.toFloat()), limites.first.toFloat()..limites.last.toFloat(), limites.last - limites.first - 1)
                    setProgress { v -> avisar(v.roundToInt().coerceIn(limites)); true }
                } else disabled()
            },
    ) {
        // El marcador asoma fuera de la cinta: por arriba si es horizontal, por la izquierda si es vertical.
        val bola = 14.dp.toPx()
        val margen = bola * 1.5f
        val degradado = if (vertical) Brush.verticalGradient(listOf(c.trazoFin, c.trazoInicio)) else Brush.horizontalGradient(listOf(c.trazoInicio, c.trazoFin))
        val centro = if (vertical) size.height / 2 else size.width / 2
        if (vertical) drawRect(degradado, Offset(margen, 0f), Size(size.width - margen, size.height)) else drawRect(degradado, Offset(0f, margen), Size(size.width, size.height - margen))
        val fondo = (if (vertical) size.width else size.height) - margen
        val alcanza = ceil(centro / pasoPx).toInt() + 1
        for (i in (floor(p).toInt() - alcanza).coerceAtLeast(limites.first)..(ceil(p).toInt() + alcanza).coerceAtMost(limites.last)) {
            val d = centro - sentido * (i - p) * pasoPx
            val largo = fondo * when { i % larga == 0 -> 0.46f; i % media == 0 -> 0.34f; else -> 0.22f }
            val grosor = if (i % larga == 0) 3.5.dp.toPx() else 2.dp.toPx()
            if (vertical) drawLine(c.sobreTrazo, Offset(margen, d), Offset(margen + largo, d), grosor) else drawLine(c.sobreTrazo, Offset(d, margen), Offset(d, margen + largo), grosor)
            if (i % larga == 0) etiqueta(i)?.let { t ->
                val m = medidor.measure(t, letra, softWrap = false, maxLines = 1)
                val donde = if (vertical) Offset(size.width - m.size.width - 10.dp.toPx(), d - m.size.height / 2f) else Offset(d - m.size.width / 2f, size.height - m.size.height - 14.dp.toPx())
                // Fuera de la cinta no se escribe: en el borde se vería un número cortado.
                if (vertical || (donde.x >= 0 && donde.x + m.size.width <= size.width)) drawText(m, topLeft = donde)
            }
        }
        val marca = c.marcador
        // Un borde del color de los números: una aguja clara sobre una cinta clara también se ve.
        val filo = 10.dp.toPx()
        if (vertical) drawLine(c.sobreTrazo, Offset(margen, centro), Offset(margen + fondo * 0.5f, centro), filo, StrokeCap.Round) else drawLine(c.sobreTrazo, Offset(centro, margen), Offset(centro, margen + fondo * 0.5f), filo, StrokeCap.Round)
        if (vertical) {
            drawLine(marca, Offset(bola, centro), Offset(margen + fondo * 0.5f, centro), 7.dp.toPx(), StrokeCap.Round); drawCircle(marca, bola, Offset(bola, centro))
        } else {
            drawLine(marca, Offset(centro, bola), Offset(centro, margen + fondo * 0.5f), 7.dp.toPx(), StrokeCap.Round); drawCircle(marca, bola, Offset(centro, bola))
        }
    }
}
