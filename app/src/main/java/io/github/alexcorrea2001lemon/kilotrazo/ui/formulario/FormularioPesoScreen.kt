package io.github.alexcorrea2001lemon.kilotrazo.ui.formulario

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaCorta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Barra
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Dialogo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FormularioPesoScreen(vm: FormularioPesoViewModel, alVolver: () -> Unit, alGuardar: (String, Deshacer) -> Unit) {
    val e by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        vm.hecho.collect { d -> alGuardar(if (d.creados.isNotEmpty()) "Peso guardado" else "Peso actualizado", d); alVolver() }
    }
    LifecycleStartEffect(vm) { vm.alVolver(); onStopOrDispose {} }
    val gestor = LocalFocusManager.current
    var enNotas by remember { mutableStateOf(false) }
    val conTecladoMovil = enNotas && WindowInsets.isImeVisible
    val valor: @Composable () -> Unit = { ValorGrande(e, alTocar = { gestor.clearFocus(); vm.cursor(it) }) }
    val datos: @Composable () -> Unit = {
        SelectorFecha(e.fecha, e.hoy, vm::fecha)
        SelectorHora(e.hora, vm::hora)
        CampoNotas(e.notas, vm::notas, Modifier.onFocusChanged { enNotas = it.isFocused })
    }
    val teclado: @Composable () -> Unit = {
        TecladoValor(vm::teclear, alListo = { vm.guardar() }, listoActivo = e.cargado && !e.guardando && e.texto.isNotEmpty())
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        Barra(if (e.id == null) "Apuntar peso" else "Corregir peso", alVolver = alVolver)
        BoxWithConstraints(Modifier.weight(1f).navigationBarsPadding()) {
            if (maxWidth > maxHeight && maxHeight < 520.dp) { // móvil en horizontal: datos a un lado y teclado al otro
                Row(Modifier.fillMaxSize().padding(horizontal = Espacio.l), horizontalArrangement = Arrangement.spacedBy(Espacio.xl)) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Espacio.m)) { valor(); datos() }
                    if (!conTecladoMovil) Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { teclado() }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(horizontal = Espacio.l)) {
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Espacio.m),
                        verticalArrangement = Arrangement.spacedBy(Espacio.m),
                    ) { valor(); datos() }
                    // Nunca los dos teclados a la vez.
                    if (!conTecladoMovil) teclado()
                }
            }
        }
    }
    when (val a = e.aviso) {
        is AvisoForm.CambioRaro -> Dialogo(
            onDismissRequest = vm::cerrarAviso,
            title = { Text("¿Está bien el peso?") },
            text = { Text("${e.texto} ${e.unidad.simbolo} es muy distinto ${if (e.discreto) "del" else "de los ${formatearPeso(a.cercano.gramos, e.unidad)} del"} ${fechaCorta(a.cercano.fecha)}.") },
            confirmButton = { Button(onClick = { vm.guardar(confirmado = true) }) { Text("Está bien") } },
            dismissButton = { TextButton(onClick = vm::cerrarAviso) { Text("Corregir") } },
        )
        is AvisoForm.Ocupado -> Dialogo(
            onDismissRequest = vm::cerrarAviso,
            title = { Text("Ese día ya tiene un peso") },
            text = { Text("El ${fechaCorta(a.existente.fecha)} ya apuntaste ${if (e.discreto) "tu peso" else formatearPeso(a.existente.gramos, e.unidad)}. Si lo sustituyes, el anterior irá a la papelera.") },
            confirmButton = { Button(onClick = { vm.guardar(confirmado = true, sustituir = true) }) { Text("Sustituir") } },
            dismissButton = {
                Row {
                    TextButton(onClick = vm::cerrarAviso) { Text("Cancelar") }
                    TextButton(onClick = { vm.abrirExistente(a.existente) }) { Text("Abrir el que hay") }
                }
            },
        )
        null -> Unit
    }
}

/** El peso en grande. Al tocar una cifra, el cursor se pone ahí. */
@Composable
private fun ValorGrande(e: EstadoFormPeso, alTocar: (Int) -> Unit) {
    val c = LocalColoresKiloTrazo.current
    val marca = MaterialTheme.colorScheme.primary
    var disposicion by remember { mutableStateOf<TextLayoutResult?>(null) }
    val suave = e.texto.isEmpty() || e.esSugerencia
    val conCursor = !suave && !e.intacto
    Column(Modifier.fillMaxWidth().padding(vertical = Espacio.s), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.semantics(mergeDescendants = true) {
                contentDescription = when {
                    e.texto.isEmpty() -> "Peso vacío"
                    e.tapado -> "Peso oculto"
                    else -> "Peso: ${e.texto} ${e.unidad.simbolo}"
                }
                liveRegion = LiveRegionMode.Polite
            },
        ) {
            Text(
                if (e.tapado) "••" else e.texto.ifEmpty { "0,0" }, fontSize = 56.sp, lineHeight = 64.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                color = if (suave) c.textoSuave else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.displayMedium, onTextLayout = { disposicion = it },
                modifier = Modifier.clearAndSetSemantics {}
                    .pointerInput(e.texto) { detectTapGestures { p -> if (e.texto.isNotEmpty()) disposicion?.let { alTocar(it.getOffsetForPosition(p)) } } }
                    .drawWithContent {
                        drawContent()
                        val d = disposicion
                        if (conCursor && d != null && e.cursor <= d.layoutInput.text.length) {
                            val r = d.getCursorRect(e.cursor)
                            drawRect(marca, Offset((r.left - 1.dp.toPx()).coerceAtLeast(0f), r.top + r.height * 0.14f), Size(2.dp.toPx(), r.height * 0.72f))
                        }
                    },
            )
            Text(" ${e.unidad.simbolo}", style = MaterialTheme.typography.headlineSmall, color = c.textoSuave, modifier = Modifier.clearAndSetSemantics {}.padding(bottom = Espacio.s))
        }
        val nota = e.error ?: when {
            e.tapado -> "Oculto. Escribe el nuevo para cambiarlo"
            e.esSugerencia -> "Tu último peso. Escribe el nuevo o ajústalo con ±0,1"
            e.intacto -> "Escribe el nuevo o toca una cifra para cambiarla"
            else -> null
        }
        if (nota != null) {
            Text(
                nota, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium,
                color = if (e.error != null) MaterialTheme.colorScheme.error else c.textoSuave,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}
