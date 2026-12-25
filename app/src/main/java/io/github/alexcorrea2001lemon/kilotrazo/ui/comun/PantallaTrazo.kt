package io.github.alexcorrea2001lemon.kilotrazo.ui.comun

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.ColoresKiloTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo

/** Desde este ancho (tablet en horizontal), la cabecera va a la izquierda y la hoja a la derecha. */
private const val ANCHO_DOS_COLUMNAS = 840
internal val RADIO_HOJA = 32.dp

/**
 * La forma de las pantallas principales: arriba, sobre azul noche, lo que se mira; abajo, en una hoja, los datos.
 * Las dos partes se desplazan juntas. La [barra], si la hay, se queda fija arriba y lleva el color del trazo.
 */
@Composable
fun PantallaTrazo(relleno: PaddingValues, cabecera: @Composable ColumnScope.() -> Unit, hoja: @Composable ColumnScope.() -> Unit, barra: (@Composable () -> Unit)? = null) {
    val c = LocalColoresKiloTrazo.current
    val conHora = if (barra == null) Modifier.statusBarsPadding() else Modifier
    val arriba: @Composable (Modifier) -> Unit = { m ->
        CompositionLocalProvider(LocalContentColor provides c.sobreCabecera) { Column(m.background(c.cabecera).then(conHora), content = cabecera) }
    }
    val abajo: @Composable (Modifier) -> Unit = { m -> CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) { Column(m.padding(Espacio.xxl), verticalArrangement = Arrangement.spacedBy(Espacio.xl), content = hoja) } }
    // Sin la barra de pestañas de abajo hay que apartarse de los botones de Android.
    val alPie = if (relleno.calculateBottomPadding() == 0.dp) Modifier.navigationBarsPadding() else Modifier
    Column(Modifier.fillMaxSize().background(c.hoja).padding(bottom = relleno.calculateBottomPadding())) {
        if (barra != null) CompositionLocalProvider(LocalContentColor provides c.sobreTrazo) { Box(Modifier.fillMaxWidth().fondoTrazo().statusBarsPadding()) { barra() } }
        if (LocalConfiguration.current.screenWidthDp >= ANCHO_DOS_COLUMNAS) {
            Row(Modifier.weight(1f).fillMaxWidth()) {
                Box(Modifier.weight(1.1f).fillMaxHeight().background(c.cabecera)) { arriba(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) }
                Box(Modifier.weight(1f).fillMaxHeight()) { abajo(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).then(conHora).then(alPie)) }
            }
        } else {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                arriba(Modifier.fillMaxWidth())
                // Detrás de las esquinas redondeadas sigue la cabecera.
                Box(Modifier.fillMaxWidth().background(c.cabecera)) {
                    // Se pinta la forma, sin recortar: así ningún toque depende de ella.
                    abajo(Modifier.fillMaxWidth().background(c.hoja, RoundedCornerShape(topStart = RADIO_HOJA, topEnd = RADIO_HOJA)).then(alPie))
                }
            }
        }
    }
}

/**
 * El degradado de la cinta. Va de lado a lado de la pantalla, ocupe lo que ocupe esta pieza: así, dos piezas seguidas parecen una sola.
 * Se pinta la [forma], sin recortar.
 */
@Composable
fun Modifier.fondoTrazo(forma: Shape = RectangleShape): Modifier {
    val c = LocalColoresKiloTrazo.current
    var x by remember { mutableFloatStateOf(0f) }
    var total by remember { mutableFloatStateOf(0f) }
    return onPlaced { x = it.positionInRoot().x; total = it.findRootCoordinates().size.width.toFloat() }.drawBehind {
        drawOutline(forma.createOutline(size, layoutDirection, this), Brush.horizontalGradient(listOf(c.trazoInicio, c.trazoFin), startX = -x, endX = maxOf(total, size.width) - x))
    }
}

/** Título y acciones de la cabecera. */
@Composable
fun BarraCabecera(titulo: @Composable RowScope.() -> Unit, acciones: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = Espacio.xxl, end = Espacio.m, top = Espacio.s), verticalAlignment = Alignment.CenterVertically,
) { titulo(); acciones() }

@Composable
fun RowScope.TituloCabecera(texto: String) =
    Text(texto, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).semantics { heading() })

/** La acción de cada pantalla, en el color del trazo. */
@Composable
fun BotonPrincipal(texto: String, modifier: Modifier = Modifier, activo: Boolean = true, alPulsar: () -> Unit) {
    val c = LocalColoresKiloTrazo.current
    Button(
        onClick = alPulsar, enabled = activo, modifier = modifier.fillMaxWidth().heightIn(min = 56.dp), shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = c.accion, contentColor = c.sobreTrazo),
    ) { Text(texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
}

/** − y + redondos, para afinar un valor de paso en paso. */
@Composable
fun BotonPaso(mas: Boolean, descripcion: String, activo: Boolean = true, alPulsar: () -> Unit) = OutlinedButton(
    onClick = alPulsar, enabled = activo, shape = CircleShape, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(56.dp),
    border = androidx.compose.foundation.BorderStroke(2.dp, LocalContentColor.current.copy(alpha = if (activo) 1f else 0.4f)),
    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
) { Icon(if (mas) Iconos.Mas else Iconos.Menos, descripcion, Modifier.size(24.dp)) }

/** ¿La hora y la batería van en oscuro? Claras sobre la cabecera; sobre la barra de color, como su texto; en el resto, según el tema. */
internal fun iconosOscuros(c: ColoresKiloTrazo, conBarra: Boolean, sobreCabecera: Boolean): Boolean = when {
    !sobreCabecera -> !c.esOscuro
    conBarra -> c.sobreTrazo.luminance() < 0.5f
    else -> false
}

@Composable
fun IconosDeSistema(conBarra: Boolean, sobreCabecera: Boolean) {
    val vista = LocalView.current
    val c = LocalColoresKiloTrazo.current
    if (vista.isInEditMode) return
    SideEffect {
        val ventana = (vista.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(ventana, vista).apply {
            isAppearanceLightStatusBars = iconosOscuros(c, conBarra, sobreCabecera)
            isAppearanceLightNavigationBars = !c.esOscuro
        }
    }
}

/** Una cifra tan grande como quepa: con más dígitos o con la letra del móvil muy grande se encoge, en vez de cortarse. [maximo] y las demás, en sp. */
@Composable
fun NumeroGrande(texto: String, maximo: Int, modifier: Modifier = Modifier, color: Color = Color.Unspecified, alineado: Alignment = Alignment.CenterStart, alPulsar: Modifier = Modifier) {
    BoxWithConstraints(modifier, contentAlignment = alineado) {
        val estilo = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = (-0.03).em, fontFeatureSettings = "pnum")
        val medidor = rememberTextMeasurer()
        val ancho = constraints.maxWidth
        val densidad = LocalDensity.current
        val letra = remember(texto, ancho, estilo, densidad) {
            generateSequence(maximo) { (it * 0.88f).toInt() }.takeWhile { it > 20 }.firstOrNull { medidor.measure(texto, estilo.copy(fontSize = it.sp, lineHeight = it.sp), softWrap = false).size.width <= ancho } ?: 20
        }
        Text(texto, style = estilo.copy(fontSize = letra.sp, lineHeight = (letra * 1.05f).sp), softWrap = false, color = color, modifier = alPulsar)
    }
}
