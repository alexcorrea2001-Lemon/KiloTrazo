package io.github.alexcorrea2001lemon.kilotrazo.ui.historial

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalPreferenciasUi

/** Un peso de una lista: el día, cuándo fue, lo que cambió y cuánto. [alBorrar]: también como acción de TalkBack. */
@Composable
internal fun FichaPeso(f: FilaUi, alPulsar: () -> Unit, alBorrar: (() -> Unit)? = null) {
    val compacto = LocalPreferenciasUi.current.compacto
    val grande = LocalDensity.current.fontScale > 1.3f
    val suave = LocalColoresKiloTrazo.current.textoSuave
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainer).clickable(onClick = alPulsar)
            .heightIn(min = if (compacto) 52.dp else 64.dp).padding(start = Espacio.s, end = Espacio.l, top = Espacio.xs, bottom = Espacio.xs)
            .semantics(mergeDescendants = true) { if (alBorrar != null) customActions = listOf(CustomAccessibilityAction("Borrar") { alBorrar(); true }) },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.m),
    ) {
        Column(
            Modifier.clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceContainerHighest).widthIn(min = 48.dp).heightIn(min = if (compacto) 42.dp else 48.dp).padding(horizontal = Espacio.xs),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            Text(f.dia, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(f.mes, style = MaterialTheme.typography.labelMedium, color = suave)
        }
        Column(Modifier.weight(1f)) {
            Text(f.cuando, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (f.notas.isNotBlank()) Text(f.notas, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = suave)
        }
        val cambio: @Composable () -> Unit = { if (f.diferencia != null) Text(f.diferencia, style = MaterialTheme.typography.bodyMedium, color = suave, maxLines = 1) }
        if (!grande) cambio()
        Column(horizontalAlignment = Alignment.End) {
            Text(f.valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
            if (grande) cambio()
        }
    }
}
