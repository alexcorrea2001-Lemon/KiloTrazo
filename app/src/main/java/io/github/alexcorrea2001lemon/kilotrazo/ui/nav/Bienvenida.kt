package io.github.alexcorrea2001lemon.kilotrazo.ui.nav

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.Ajustes
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.AjustesViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonPrincipal
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.ImagenLogo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo

/** Primera vez: qué hace la app, dónde están los datos y las unidades. Una sola pantalla. */
@Composable
fun Bienvenida(ajustes: Ajustes, vm: AjustesViewModel, alTerminar: () -> Unit, alDrive: () -> Unit, alRestaurar: () -> Unit) = Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(Espacio.xxl),
        verticalArrangement = Arrangement.spacedBy(Espacio.l, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val suave = LocalColoresKiloTrazo.current.textoSuave
        ImagenLogo(ajustes.icono, Modifier.size(104.dp))
        Text("KiloTrazo", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text("Apunta tu peso y mira cómo evoluciona. Sin objetivos ni recordatorios.", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        Text("Tus datos se guardan cifrados en este móvil. Si quieres, también en tu Google Drive.", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = suave)
        Unidades("Peso") { UnidadPeso.entries.forEach { u -> FilterChip(ajustes.unidadPeso == u, { vm.unidadPeso(u) }, { Text(u.simbolo) }) } }
        Unidades("Altura") { UnidadLongitud.entries.forEach { u -> FilterChip(ajustes.unidadLongitud == u, { vm.unidadLongitud(u) }, { Text(u.nombre) }) } }
        BotonPrincipal("Empezar", alPulsar = alTerminar)
        Text("¿Ya la usabas en otro móvil?", style = MaterialTheme.typography.bodyMedium, color = suave)
        TextButton(onClick = alDrive) { Text("Recuperar desde Google Drive") }
        TextButton(onClick = alRestaurar) { Text("Recuperar desde un archivo") }
    }
}

@Composable
private fun Unidades(titulo: String, opciones: @Composable () -> Unit) = Row(
    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.s),
) { Text(titulo, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(end = Espacio.s)); opciones() }
