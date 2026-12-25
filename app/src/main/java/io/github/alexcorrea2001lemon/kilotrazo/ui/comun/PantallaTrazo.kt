package io.github.alexcorrea2001lemon.kilotrazo.ui.comun

import android.app.Activity
import androidx.compose.foundation.background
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
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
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

/** Desde este ancho (tablet en horizontal), lo de arriba va a la izquierda y lo de abajo a la derecha. */
private const val ANCHO_DOS_COLUMNAS = 840
internal val RADIO_PANEL = 32.dp

/**
 * La forma de las pantallas principales: [arriba] lo que se mira y [abajo] los datos. Las dos partes se desplazan juntas.
 * Con [conPanel], lo de abajo va sobre un panel de esquinas redondeadas que llega hasta el final.
 */
@Composable
fun PantallaTrazo(relleno: PaddingValues, arriba: @Composable ColumnScope.() -> Unit, abajo: @Composable ColumnScope.() -> Unit, conPanel: Boolean = false) {
    val ancha = LocalConfiguration.current.screenWidthDp >= ANCHO_DOS_COLUMNAS
    val fondo = MaterialTheme.colorScheme.background
    val panel = if (conPanel) MaterialTheme.colorScheme.surfaceContainer else fondo
    val datos: @Composable (Modifier) -> Unit = { m ->
        Column(m.padding(horizontal = if (conPanel) Espacio.xxl else Espacio.l).padding(top = if (conPanel || ancha) Espacio.xl else 0.dp, bottom = Espacio.l), verticalArrangement = Arrangement.spacedBy(Espacio.m), content = abajo)
    }
    // Sin la barra de pestañas de abajo hay que apartarse de los botones de Android.
    val alPie = if (relleno.calculateBottomPadding() == 0.dp) Modifier.navigationBarsPadding() else Modifier
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Box(Modifier.fillMaxSize().background(panel).padding(bottom = relleno.calculateBottomPadding())) {
            if (ancha) Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1.1f).fillMaxHeight().background(fondo)) { Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).statusBarsPadding().then(alPie), content = arriba) }
                Box(Modifier.weight(1f).fillMaxHeight()) { datos(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).statusBarsPadding().then(alPie)) }
            } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Column(Modifier.fillMaxWidth().background(fondo).statusBarsPadding(), content = arriba)
                // Se pinta la forma, sin recortar: así ningún toque depende de ella. Detrás de las esquinas sigue el fondo.
                if (conPanel) Box(Modifier.fillMaxWidth().background(fondo)) { datos(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(topStart = RADIO_PANEL, topEnd = RADIO_PANEL)).then(alPie)) }
                else datos(Modifier.fillMaxWidth().then(alPie))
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

/** Título y acciones de las pantallas principales. */
@Composable
fun BarraPrincipal(titulo: @Composable RowScope.() -> Unit, acciones: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = Espacio.xxl, end = Espacio.m, top = Espacio.s), verticalAlignment = Alignment.CenterVertically,
) { titulo(); acciones() }

@Composable
fun RowScope.TituloPrincipal(texto: String) =
    Text(texto, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).semantics { heading() })

/** El degradado del trazo, de lado a lado de la pieza que lo use. */
@Composable
fun degradado(): Brush = LocalColoresKiloTrazo.current.let { Brush.horizontalGradient(listOf(it.trazoInicio, it.trazoFin)) }

/** La acción de cada pantalla, en el color del trazo. */
@Composable
fun BotonPrincipal(texto: String, modifier: Modifier = Modifier, activo: Boolean = true, alPulsar: () -> Unit) = Button(
    onClick = alPulsar, enabled = activo, modifier = modifier.fillMaxWidth().heightIn(min = 56.dp).then(if (activo) Modifier.background(degradado(), CircleShape) else Modifier), shape = CircleShape,
    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = LocalColoresKiloTrazo.current.sobreTrazo),
) { Text(texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }

/** Un botón redondo que no es la acción principal. */
@Composable
fun BotonRedondo(icono: ImageVector, descripcion: String, activo: Boolean = true, alPulsar: () -> Unit) = FilledIconButton(
    onClick = alPulsar, enabled = activo, shape = CircleShape, modifier = Modifier.size(56.dp),
    colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = MaterialTheme.colorScheme.onSurface),
) { Icon(icono, descripcion, Modifier.size(24.dp)) }

/** − y + para afinar un valor de paso en paso. */
@Composable
fun BotonPaso(mas: Boolean, descripcion: String, activo: Boolean = true, alPulsar: () -> Unit) = BotonRedondo(if (mas) Iconos.Mas else Iconos.Menos, descripcion, activo, alPulsar)

/** Un nombre pequeño y su valor debajo. */
@Composable
fun DatoCorto(nombre: String, valor: String, modifier: Modifier = Modifier) = Column(modifier.semantics(mergeDescendants = true) {}) {
    Text(nombre, style = MaterialTheme.typography.bodyMedium, color = LocalColoresKiloTrazo.current.textoSuave)
    Text(valor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
}

/** Un nombre a la izquierda y su valor a la derecha. */
@Composable
fun FilaDato(nombre: String, valor: String, detalle: String? = null) = Row(
    Modifier.fillMaxWidth().heightIn(min = 44.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.m),
) {
    val suave = LocalColoresKiloTrazo.current.textoSuave
    Column(Modifier.weight(1f)) {
        Text(nombre, style = MaterialTheme.typography.bodyLarge, color = suave)
        if (detalle != null) Text(detalle, style = MaterialTheme.typography.bodyMedium, color = suave)
    }
    Text(valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

/** ¿La hora y la batería van en oscuro? Sobre el color del trazo, como su texto; en el resto, según el tema. */
internal fun iconosOscuros(c: ColoresKiloTrazo, sobreTrazo: Boolean): Boolean = if (sobreTrazo) c.sobreTrazo.luminance() < 0.5f else !c.esOscuro

@Composable
fun IconosDeSistema(sobreTrazo: Boolean) {
    val vista = LocalView.current
    val c = LocalColoresKiloTrazo.current
    if (vista.isInEditMode) return
    SideEffect {
        val ventana = (vista.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(ventana, vista).apply {
            isAppearanceLightStatusBars = iconosOscuros(c, sobreTrazo)
            isAppearanceLightNavigationBars = !c.esOscuro
        }
    }
}

/** Una cifra tan grande como quepa: con más dígitos o con la letra del móvil muy grande se encoge, en vez de cortarse. [maximo] y las demás, en sp. */
@Composable
fun NumeroGrande(texto: String, maximo: Int, modifier: Modifier = Modifier, color: Color = Color.Unspecified, alineado: Alignment = Alignment.CenterStart, alPulsar: Modifier = Modifier) {
    BoxWithConstraints(modifier, contentAlignment = alineado) {
        val estilo = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.03).em, fontFeatureSettings = "pnum")
        val medidor = rememberTextMeasurer()
        val ancho = constraints.maxWidth
        val densidad = LocalDensity.current
        val letra = remember(texto, ancho, estilo, densidad) {
            generateSequence(maximo) { (it * 0.88f).toInt() }.takeWhile { it > 20 }.firstOrNull { medidor.measure(texto, estilo.copy(fontSize = it.sp, lineHeight = it.sp), softWrap = false).size.width <= ancho } ?: 20
        }
        Text(texto, style = estilo.copy(fontSize = letra.sp, lineHeight = (letra * 1.05f).sp), softWrap = false, color = color, modifier = alPulsar)
    }
}
