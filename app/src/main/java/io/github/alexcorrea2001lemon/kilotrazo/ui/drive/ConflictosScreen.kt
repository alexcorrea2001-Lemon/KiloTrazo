package io.github.alexcorrea2001lemon.kilotrazo.ui.drive

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.PantallaAjustes
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo

/** Los pesos que han cambiado en los dos sitios. Se elige una versión de cada uno. */
@Composable
fun ConflictosScreen(vm: DriveViewModel, alVolver: () -> Unit) {
    val lista by vm.conflictos.collectAsStateWithLifecycle()
    val u by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(lista, u.trabajando) { if (lista?.isEmpty() == true && !u.trabajando) alVolver() }
    PantallaAjustes("Pesos que no coinciden", alVolver, conOjo = true) {
        Text("Han cambiado en el móvil y en la hoja de Drive. Elige con cuál te quedas.", style = MaterialTheme.typography.bodyLarge)
        if (u.ocupado) LinearProgressIndicator(Modifier.fillMaxWidth())
        u.mensaje?.let { Text(it, color = if (u.esError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        lista.orEmpty().forEach { c ->
            Tarjeta {
                Lado("En el móvil", c.movil, !u.ocupado) { vm.resolver(c.id, conMovil = true) }
                HorizontalDivider(Modifier.padding(vertical = Espacio.s), color = LocalColoresKiloTrazo.current.borde)
                Lado("En la hoja", c.hoja, !u.ocupado) { vm.resolver(c.id, conMovil = false) }
            }
        }
    }
}

@Composable
private fun Lado(titulo: String, lineas: List<String>, activo: Boolean, alElegir: () -> Unit) = Column(Modifier.fillMaxWidth()) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(titulo, style = MaterialTheme.typography.bodyMedium, color = LocalColoresKiloTrazo.current.textoSuave)
        Text(lineas.first(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        lineas.drop(1).forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
    OutlinedButton(alElegir, Modifier.fillMaxWidth().padding(top = Espacio.s), enabled = activo) { Text(if (titulo == "En el móvil") "Quedarme con el del móvil" else "Quedarme con el de la hoja") }
}
