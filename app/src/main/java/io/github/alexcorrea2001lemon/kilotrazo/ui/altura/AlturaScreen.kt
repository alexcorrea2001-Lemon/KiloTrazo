package io.github.alexcorrea2001lemon.kilotrazo.ui.altura

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonPaso
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonPrincipal
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Cinta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EstadoCinta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.NumeroGrande
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo

/** [alTerminar]: al guardar, al quitarla o al dejarlo para luego. */
@Composable
fun AlturaScreen(vm: AlturaViewModel, alTerminar: () -> Unit) {
    val u by vm.ui.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.hecho.collect { alTerminar() } }
    val suave = LocalColoresKiloTrazo.current.textoSuave
    val cinta = remember { EstadoCinta() }
    if (u.cargando) return
    val cm = u.unidad == UnidadLongitud.CM
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).fillMaxHeight().statusBarsPadding().navigationBarsPadding()) {
            IconButton(onClick = alTerminar, modifier = Modifier.padding(start = Espacio.m, top = Espacio.s)) { Icon(Iconos.Atras, "Atrás") }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Espacio.xxl), verticalArrangement = Arrangement.spacedBy(Espacio.m, Alignment.CenterVertically)) {
                Text("¿Cuánto mides?", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                Text("Sirve para calcular tu IMC. La puedes cambiar en Ajustes.", style = MaterialTheme.typography.bodyLarge, color = suave)
                Spacer(Modifier.height(Espacio.m))
                NumeroGrande(
                    if (u.oculta) "••" else u.texto, 72, Modifier.fillMaxWidth(), if (u.elegida) MaterialTheme.colorScheme.onSurface else suave,
                    alPulsar = Modifier.semantics { contentDescription = if (u.oculta) "Altura oculta" else "Altura: ${u.texto}" },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Espacio.m)) {
                    BotonPaso(mas = false, if (cm) "Un centímetro menos" else "Una pulgada menos") { cinta.parar(); vm.mover(u.pasos - 1) }
                    BotonPaso(mas = true, if (cm) "Un centímetro más" else "Una pulgada más") { cinta.parar(); vm.mover(u.pasos + 1) }
                }
                Spacer(Modifier.height(Espacio.m))
                when {
                    u.oculta -> Text("Los valores están ocultos. Si mueves la cinta, pondrás una altura nueva.", style = MaterialTheme.typography.bodyLarge, color = suave)
                    u.imc != null -> Text("Tu IMC sería ${u.imc}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    !u.elegida -> Text("Desliza la cinta hasta tu altura.", style = MaterialTheme.typography.bodyLarge, color = suave)
                }
                Text("El IMC es orientativo y para adultos: no distingue el músculo de la grasa.", style = MaterialTheme.typography.bodyMedium, color = suave)
            }
            Column(Modifier.padding(horizontal = Espacio.xxl).padding(bottom = Espacio.l), horizontalAlignment = Alignment.CenterHorizontally) {
                BotonPrincipal("Guardar", activo = u.elegida || u.guardada) { vm.guardar() }
                if (u.guardada) TextButton(onClick = { vm.quitar() }) { Text("Quitar mi altura") } else TextButton(onClick = alTerminar) { Text("Ahora no") }
            }
        }
        Cinta(
            u.pasos.toFloat(), u.limites, etiqueta = { if (cm) "$it" else "${it / 12}′" }, nombre = "Altura", valor = if (u.oculta) "Oculta" else u.texto, alMover = vm::mover, estado = cinta,
            vertical = true, larga = if (cm) 10 else 12, media = if (cm) 5 else 6, paso = if (cm) 18.dp else 30.dp, modifier = Modifier.width(132.dp).fillMaxHeight(),
        )
    }
}
