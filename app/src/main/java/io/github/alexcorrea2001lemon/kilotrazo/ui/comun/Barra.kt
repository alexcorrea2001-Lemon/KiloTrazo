package io.github.alexcorrea2001lemon.kilotrazo.ui.comun

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio

/** Barra superior: título y, si hace falta, «Atrás» y acciones. */
@Composable
fun Barra(titulo: String, modifier: Modifier = Modifier, alVolver: (() -> Unit)? = null, acciones: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 64.dp).padding(horizontal = Espacio.xs), verticalAlignment = Alignment.CenterVertically) {
        if (alVolver != null) IconButton(onClick = alVolver) { Icon(Iconos.Atras, "Atrás") }
        Text(
            titulo, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f).padding(horizontal = Espacio.m).semantics { heading() },
        )
        acciones()
    }
}

/** Pantalla con barra y contenido que se desplaza. [pie] queda siempre a la vista, también con el teclado abierto. */
@Composable
fun PantallaConBarra(
    titulo: String, alVolver: () -> Unit, acciones: @Composable RowScope.() -> Unit = {}, pie: (@Composable () -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().imePadding()) {
        Barra(titulo, alVolver = alVolver, acciones = acciones)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Espacio.l)
                .then(if (pie == null) Modifier.navigationBarsPadding() else Modifier).padding(bottom = Espacio.l),
            verticalArrangement = Arrangement.spacedBy(Espacio.m), content = contenido,
        )
        if (pie != null) Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = Espacio.l, vertical = Espacio.s)) { pie() }
    }
}
