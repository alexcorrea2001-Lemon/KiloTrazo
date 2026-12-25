package io.github.alexcorrea2001lemon.kilotrazo.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Calendario
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.degradado
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo

/** [destino]: a dónde se va; [ruta]: la plantilla con la que se reconoce. */
internal data class Pestana(val ruta: String, val nombre: String, val icono: ImageVector, val destino: String = ruta)

internal val pestanas = listOf(
    Pestana(Rutas.INICIO, "Inicio", Iconos.Inicio),
    Pestana(Rutas.HISTORIAL, "Historial", Iconos.Historial),
    Pestana(Rutas.CALENDARIO, "Calendario", Iconos.Calendario),
    Pestana(Rutas.ESTADISTICAS, "Estadísticas", Iconos.Estadisticas, Rutas.estadisticas()),
)

private const val LETRA_MAXIMA = 1.15f

/** Las cuatro pestañas y, en medio, el botón para apuntar el peso. */
@Composable
internal fun BarraPestanas(ruta: String?, alIr: (Pestana) -> Unit, alApuntar: () -> Unit) = Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
    Row(Modifier.fillMaxWidth().navigationBarsPadding().heightIn(min = 76.dp).padding(horizontal = Espacio.xs).selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
        // Cuatro nombres en un móvil estrecho: la letra crece solo hasta donde «Estadísticas» cabe entera.
        val d = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(LETRA_MAXIMA))) {
            pestanas.forEachIndexed { i, p ->
                if (i == pestanas.size / 2) BotonApuntar(alApuntar)
                val elegida = ruta == p.ruta
                val color = if (elegida) MaterialTheme.colorScheme.onSurface else LocalColoresKiloTrazo.current.textoSuave
                Column(
                    Modifier.weight(1f).clip(MaterialTheme.shapes.medium).selectable(elegida, role = Role.Tab) { alIr(p) }.padding(vertical = Espacio.s),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Espacio.xs),
                ) {
                    Icon(p.icono, null, Modifier.size(25.dp), tint = color)
                    Text(p.nombre, style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.sp), fontWeight = if (elegida) FontWeight.SemiBold else FontWeight.Medium, color = color, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
internal fun BotonApuntar(alPulsar: () -> Unit) = Box(
    Modifier.padding(horizontal = 3.dp).size(58.dp).clip(CircleShape).background(degradado()).clickable(role = Role.Button, onClick = alPulsar), contentAlignment = Alignment.Center,
) { Icon(Iconos.Mas, "Apuntar peso", Modifier.size(28.dp), tint = LocalColoresKiloTrazo.current.sobreTrazo) }
