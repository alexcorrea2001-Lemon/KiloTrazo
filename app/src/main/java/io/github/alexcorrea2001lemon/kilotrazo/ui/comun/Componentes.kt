package io.github.alexcorrea2001lemon.kilotrazo.ui.comun

import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import kotlin.math.roundToInt

/** Vibración corta de confirmación. */
@Composable
fun rememberHaptica(): () -> Unit {
    val view = LocalView.current
    val activa = io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalPreferenciasUi.current.vibracion
    return remember(view, activa) {
        {
            if (activa) {
                val tipo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK
                view.performHapticFeedback(tipo)
            }
        }
    }
}

/** Valor que «cuenta» hasta el nuevo. Si Android tiene las animaciones quitadas, cambia al instante. */
@Composable
fun ValorAnimado(valor: Int, formato: (Int) -> String, estilo: TextStyle, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    var desde by remember { mutableIntStateOf(valor) }
    var hasta by remember { mutableIntStateOf(valor) }
    val progreso = remember { Animatable(1f) }
    // Al terminar es el valor exacto, gramo a gramo.
    val mostrado = if (progreso.value >= 1f) hasta else desde + ((hasta - desde) * progreso.value).roundToInt()
    LaunchedEffect(valor) {
        if (valor != hasta) {
            desde = mostrado
            hasta = valor
            progreso.snapTo(0f)
            progreso.animateTo(1f, tween(durationMillis = 650, easing = FastOutSlowInEasing))
        }
    }
    val final = formato(valor)
    Text(text = formato(mostrado), style = estilo, color = color, modifier = modifier.semantics { contentDescription = final })
}

@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    fondo: Color = MaterialTheme.colorScheme.surfaceContainer,
    relleno: Boolean = true,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = fondo,
        border = BorderStroke(1.dp, LocalColoresKiloTrazo.current.borde),
    ) {
        Column(
            modifier = if (relleno) Modifier.padding(Espacio.l) else Modifier,
            verticalArrangement = if (relleno) Arrangement.spacedBy(Espacio.s) else Arrangement.Top,
            content = contenido,
        )
    }
}

@Composable
fun Avatar(texto: String, fondo: Color = MaterialTheme.colorScheme.surfaceVariant, color: Color = MaterialTheme.colorScheme.onSurface, icono: ImageVector? = null) {
    Box(Modifier.size(40.dp).background(fondo, CircleShape), contentAlignment = Alignment.Center) {
        if (icono != null) {
            Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        } else {
            Text(texto.take(1).uppercase(), color = color, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun Etiqueta(texto: String, fondo: Color, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(fondo, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(texto, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun EncabezadoSeccion(titulo: String, modifier: Modifier = Modifier, accion: String? = null, alPulsar: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(horizontal = Espacio.xs), verticalAlignment = Alignment.CenterVertically) {
        Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (accion != null) TextButton(onClick = alPulsar) { Text(accion) }
    }
}

/** Estado vacío: una invitación, no un error. */
@Composable
fun EstadoVacio(icono: ImageVector, titulo: String, texto: String, modifier: Modifier = Modifier, accion: String? = null, alPulsar: () -> Unit = {}) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = Espacio.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Espacio.m),
    ) {
        DibujoVacio(icono)
        Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = LocalColoresKiloTrazo.current.textoSuave, textAlign = TextAlign.Center)
        if (accion != null) {
            Spacer(Modifier.height(Espacio.xs))
            androidx.compose.material3.Button(onClick = alPulsar) { Text(accion) }
        }
    }
}

/**
 * Dibujo de los estados vacíos: dos tarjetas inclinadas, unos puntos y el icono delante, en el color de la app.
 * Se dibuja en código (no ocupa nada) y flota un poco (si «Quitar animaciones» está activo, se queda quieto).
 */
@Composable
fun DibujoVacio(icono: ImageVector) {
    val acento = MaterialTheme.colorScheme.primary
    val fondo = MaterialTheme.colorScheme.primaryContainer
    val tarjeta = MaterialTheme.colorScheme.surfaceContainerHigh
    val borde = LocalColoresKiloTrazo.current.borde
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "flotar")
    val flota by t.animateFloat(
        0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(2400), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "flota",
    )
    Box(Modifier.size(width = 150.dp, height = 112.dp), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            drawCircle(fondo, radius = h * 0.48f, center = androidx.compose.ui.geometry.Offset(w / 2, h / 2))
            fun carta(dx: Float, giro: Float) = rotate(giro, pivot = androidx.compose.ui.geometry.Offset(w / 2 + dx, h / 2)) {
                val tl = androidx.compose.ui.geometry.Offset(w / 2 + dx - w * 0.2f, h * 0.24f)
                val tam = androidx.compose.ui.geometry.Size(w * 0.4f, h * 0.52f)
                drawRoundRect(tarjeta, tl, tam, androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()))
                drawRoundRect(borde, tl, tam, androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                drawRoundRect(acento.copy(alpha = 0.35f), tl + androidx.compose.ui.geometry.Offset(w * 0.05f, h * 0.08f), androidx.compose.ui.geometry.Size(w * 0.18f, 5.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
            }
            carta(-w * 0.12f, -10f)
            carta(w * 0.12f, 10f)
            val sube = flota * 4.dp.toPx()
            drawCircle(acento.copy(alpha = 0.85f), 7.dp.toPx(), androidx.compose.ui.geometry.Offset(w * 0.16f, h * 0.30f - sube))
            drawCircle(acento.copy(alpha = 0.5f), 5.dp.toPx(), androidx.compose.ui.geometry.Offset(w * 0.86f, h * 0.24f + sube))
            drawCircle(acento.copy(alpha = 0.65f), 4.dp.toPx(), androidx.compose.ui.geometry.Offset(w * 0.82f, h * 0.80f - sube))
        }
        Box(
            Modifier.offset(y = (-3 * flota).dp).size(52.dp).background(acento, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icono, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(26.dp))
        }
    }
}

/**
 * Filas de carga: la forma de la lista mientras llegan los datos (en vez de una pantalla en blanco).
 * Laten suavemente; con «Quitar animaciones» se quedan quietas.
 */
@androidx.compose.runtime.Composable
fun FilasEsqueleto(filas: Int = 5, modifier: Modifier = Modifier) {
    val pulso = androidx.compose.animation.core.rememberInfiniteTransition(label = "esqueleto")
    val alfa by pulso.animateFloat(
        0.35f, 0.7f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(800), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "alfa",
    )
    val tono = MaterialTheme.colorScheme.surfaceVariant
    Column(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "Cargando" },
        verticalArrangement = Arrangement.spacedBy(Espacio.s),
    ) {
        repeat(filas) {
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainer).padding(Espacio.l),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.m),
            ) {
                Box(Modifier.size(40.dp).graphicsLayer { alpha = alfa }.background(tono, androidx.compose.foundation.shape.CircleShape))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.fillMaxWidth(0.55f).height(12.dp).graphicsLayer { alpha = alfa }.background(tono, MaterialTheme.shapes.small))
                    Box(Modifier.fillMaxWidth(0.35f).height(10.dp).graphicsLayer { alpha = alfa }.background(tono, MaterialTheme.shapes.small))
                }
                Box(Modifier.width(56.dp).height(12.dp).graphicsLayer { alpha = alfa }.background(tono, MaterialTheme.shapes.small))
            }
        }
    }
}
