package io.github.alexcorrea2001lemon.kilotrazo.ui.historial

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonOjo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonPrincipal
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonRedondo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.CintaFija
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.DatoCorto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.NumeroGrande
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import kotlinx.coroutines.launch

private const val LETRA_PESO = 84
private const val MS_SALIDA = 260

/** Un peso, señalado en la cinta, con el de antes y el de después. */
@Composable
fun DetalleScreen(vm: DetalleViewModel, alVolver: () -> Unit, alEditar: () -> Unit, alBorrar: (String, Deshacer) -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val alcance = rememberCoroutineScope()
    var visto by remember { mutableStateOf(false) }
    LaunchedEffect(ui) { if (ui != null) visto = true else if (visto) alVolver() }
    val u = ui ?: return
    val salida = remember { Animatable(0f) }
    var borrando by remember { mutableStateOf(false) }
    // La cifra manda: la aguja de la cinta se pone a su altura, también al desplazar la pantalla.
    var cifra by remember { mutableFloatStateOf(Float.NaN) }
    val ancha = LocalDensity.current.fontScale <= 1.3f
    // Al borrar, todo se recoge antes de volver atrás.
    Row(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - salida.value; scaleX = 1f - salida.value * 0.12f; scaleY = scaleX; translationY = salida.value * 48.dp.toPx() }) {
        Column(Modifier.weight(1f).fillMaxHeight().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.padding(start = Espacio.s, top = Espacio.s)) { IconButton(onClick = alVolver) { Icon(Iconos.Atras, "Atrás") }; BotonOjo() }
            BoxWithConstraints(Modifier.weight(1f)) {
                val hueco = maxHeight * 0.14f
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = Espacio.xxl, end = Espacio.m)) {
                    Text(u.fecha, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = Espacio.m).semantics { heading() })
                    u.hora?.let { Suave(it) }
                    Spacer(Modifier.height(hueco))
                    val (valor, unidad) = u.valor.split(" ").let { it.first() to it.getOrElse(1) { "" } }
                    Row(Modifier.onGloballyPositioned { cifra = it.boundsInRoot().center.y }.clearAndSetSemantics { contentDescription = "Peso: ${u.valor}" }, verticalAlignment = Alignment.Bottom) {
                        NumeroGrande(valor, LETRA_PESO, Modifier.weight(1f, fill = false))
                        Text(" $unidad", style = MaterialTheme.typography.titleLarge, color = LocalColoresKiloTrazo.current.textoSuave, modifier = Modifier.padding(bottom = Espacio.m))
                    }
                    u.variacion?.let { Text(it, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = Espacio.xs)) }
                    u.imc?.let { Suave("IMC $it") }
                    if (u.notas.isNotBlank()) Suave(u.notas)
                    Vecinos(u.vecinos)
                    // Si solo se ha creado, no hay nada que contar.
                    if (u.cambios.size > 1) Cambios(u.cambios)
                }
            }
            Row(Modifier.padding(start = Espacio.xxl, end = Espacio.xxl, bottom = Espacio.l, top = Espacio.s), horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
                BotonRedondo(Iconos.Papelera, "Borrar", !borrando) {
                    borrando = true
                    alcance.launch { salida.animateTo(1f, tween(MS_SALIDA)); alBorrar("${u.nombre} en la papelera", vm.borrar()) }
                }
                BotonPrincipal("Corregir", Modifier.weight(1f), !borrando, alEditar)
            }
        }
        CintaFija(u.decimas, u.vecinos.map { it.decimas }, { cifra }, Modifier.width(if (ancha) 140.dp else 84.dp).fillMaxHeight().statusBarsPadding())
    }
}

@Composable
private fun Suave(texto: String) = Text(texto, style = MaterialTheme.typography.bodyLarge, color = LocalColoresKiloTrazo.current.textoSuave, modifier = Modifier.padding(top = 2.dp))

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Vecinos(l: List<VecinoUi>) {
    if (l.isNotEmpty()) FlowRow(Modifier.padding(top = Espacio.xxl), horizontalArrangement = Arrangement.spacedBy(Espacio.xl), verticalArrangement = Arrangement.spacedBy(Espacio.m)) { l.forEach { DatoCorto(it.fecha, it.valor) } }
}

@Composable
private fun Cambios(l: List<CambioUi>) = Column(Modifier.padding(top = Espacio.xxl, bottom = Espacio.l), verticalArrangement = Arrangement.spacedBy(Espacio.m)) {
    Text("Cambios", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
    l.forEach { c ->
        Column(Modifier.semantics(mergeDescendants = true) {}) {
            Text(c.texto, style = MaterialTheme.typography.bodyMedium)
            Text(c.cuando, style = MaterialTheme.typography.bodySmall, color = LocalColoresKiloTrazo.current.textoSuave)
        }
    }
}
