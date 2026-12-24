package io.github.alexcorrea2001lemon.kilotrazo.ui.formulario

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.leerPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaCorta
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoHora
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Barra
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonPaso
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonPrincipal
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Cinta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Dialogo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EstadoCinta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.NumeroGrande
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import kotlinx.coroutines.delay

private enum class Abierto { NADA, VALOR, FECHA, NOTA }

@Composable
fun FormularioPesoScreen(vm: FormularioPesoViewModel, alVolver: () -> Unit, alGuardar: (String, Deshacer) -> Unit) {
    val e by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        vm.hecho.collect { d -> alGuardar(if (d.creados.isNotEmpty()) "Peso guardado" else "Peso actualizado", d); alVolver() }
    }
    LifecycleStartEffect(vm) { vm.alVolver(); onStopOrDispose {} }
    var abierto by rememberSaveable { mutableStateOf(Abierto.NADA) }
    val cerrar = { abierto = Abierto.NADA }
    val cinta = remember { EstadoCinta() }
    Column(Modifier.fillMaxSize().imePadding()) {
        Barra(when (e.fecha) { e.hoy -> "Peso de hoy"; e.hoy.minusDays(1) -> "Peso de ayer"; else -> "Peso del ${fechaCorta(e.fecha)}" }, alVolver = alVolver)
        BoxWithConstraints(Modifier.weight(1f)) {
            val alto = maxHeight
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(if (alto > 560.dp) 40.dp else Espacio.xs))
                ValorPeso(e, alAjustar = { cinta.parar(); vm.ajustar(it) }) { cinta.parar(); abierto = Abierto.VALOR }
                Spacer(Modifier.height(if (alto > 560.dp) 40.dp else Espacio.m))
                Cinta(
                    posicion = e.posicionCinta, limites = e.limites,
                    etiqueta = { if (e.tapado) null else "${it / 10}" }, nombre = "Peso", valor = if (e.tapado) "Oculto" else e.texto.ifEmpty { "Sin poner" } + if (e.texto.isEmpty()) "" else " ${e.unidad.simbolo}",
                    alMover = vm::deslizar, estado = cinta, activa = e.cargado && !e.tapado && !e.guardando,
                    // Empezar a deslizar desde el borde no debe contar como «Atrás».
                    modifier = Modifier.fillMaxWidth().height(172.dp).systemGestureExclusion(),
                )
                Text(
                    e.error ?: when {
                        e.tapado -> "Oculto. Toca el valor para escribir otro"
                        e.texto.isEmpty() -> "Desliza la cinta hasta tu peso, o toca el número para escribirlo"
                        else -> "Desliza la cinta, o toca el número para escribirlo"
                    },
                    color = if (e.error != null) MaterialTheme.colorScheme.error else LocalColoresKiloTrazo.current.textoSuave, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = Espacio.xxl, vertical = Espacio.l).semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
        Column(Modifier.navigationBarsPadding().padding(horizontal = Espacio.xxl).padding(bottom = Espacio.l), verticalArrangement = Arrangement.spacedBy(Espacio.m)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Espacio.s, Alignment.CenterHorizontally)) {
                FilledTonalButton(onClick = { abierto = Abierto.FECHA }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(listOfNotNull(when (e.fecha) { e.hoy -> "Hoy"; e.hoy.minusDays(1) -> "Ayer"; else -> fechaCorta(e.fecha) }, e.hora?.let(::textoHora)).joinToString(", "))
                }
                FilledTonalButton(onClick = { abierto = Abierto.NOTA }, modifier = Modifier.weight(1f, fill = false).heightIn(min = 48.dp)) {
                    Text(e.notas.ifBlank { "Añadir nota" }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            BotonPrincipal("Guardar", activo = e.sePuedeGuardar) { cinta.parar(); vm.guardar() }
        }
    }
    when (abierto) {
        Abierto.NADA -> Unit
        Abierto.VALOR -> EscribirPeso(if (e.tapado) "" else e.texto, e, cerrar) { vm.escribir(it); cerrar() }
        Abierto.FECHA -> Dialogo(
            onDismissRequest = cerrar, title = { Text("Fecha y hora") }, confirmButton = { Button(onClick = cerrar) { Text("Listo") } },
            text = { Column(verticalArrangement = Arrangement.spacedBy(Espacio.m)) { SelectorFecha(e.fecha, e.hoy, vm::fecha); SelectorHora(e.hora, vm::hora) } },
        )
        Abierto.NOTA -> Dialogo(onDismissRequest = cerrar, title = { Text("Nota") }, confirmButton = { Button(onClick = cerrar) { Text("Listo") } }, text = { CampoNotas(e.notas, vm::notas) })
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

/** El peso en grande entre − y +. Al tocarlo se escribe. */
@Composable
private fun ValorPeso(e: EstadoFormPeso, alAjustar: (Int) -> Unit, alEscribir: () -> Unit) {
    val suave = LocalColoresKiloTrazo.current.textoSuave
    val texto = if (e.tapado) "••" else e.texto.ifEmpty { "–" }
    Row(Modifier.fillMaxWidth().padding(horizontal = Espacio.xl), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        BotonPaso(mas = false, "Restar una décima", activo = e.cargado && !e.tapado) { alAjustar(-1) }
        NumeroGrande(
            texto, 96, Modifier.weight(1f).padding(horizontal = Espacio.s), if (e.esSugerencia || e.texto.isEmpty()) suave else MaterialTheme.colorScheme.onSurface, Alignment.Center,
            Modifier.clip(MaterialTheme.shapes.small).clickable(enabled = e.cargado, role = Role.Button, onClickLabel = "Escribir el peso", onClick = alEscribir).semantics {
                contentDescription = when { e.tapado -> "Peso oculto"; e.texto.isEmpty() -> "Peso vacío"; else -> "Peso: ${e.texto} ${e.unidad.simbolo}" }
            },
        )
        BotonPaso(mas = true, "Sumar una décima", activo = e.cargado && !e.tapado) { alAjustar(1) }
    }
    Text(e.unidad.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    if (e.esSugerencia && !e.tapado) Text("Es tu último peso", style = MaterialTheme.typography.bodyLarge, color = suave)
}

@Composable
private fun EscribirPeso(inicial: String, e: EstadoFormPeso, alCerrar: () -> Unit, alAceptar: (String) -> Unit) {
    var texto by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(inicial, TextRange(0, inicial.length))) } // seleccionado: la primera cifra lo sustituye
    var error by remember { mutableStateOf<String?>(null) }
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(150); runCatching { foco.requestFocus() } }
    fun aceptar() { leerPeso(texto.text, e.unidad).fold({ alAceptar(texto.text) }, { error = it.message }) }
    Dialogo(
        onDismissRequest = alCerrar,
        title = { Text("Escribe tu peso") },
        text = {
            OutlinedTextField(
                texto, { texto = it; error = null }, singleLine = true, label = { Text("Peso en ${e.unidad.nombre}") }, isError = error != null, supportingText = error?.let { { Text(it) } },
                textStyle = MaterialTheme.typography.headlineMedium, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { aceptar() }),
                modifier = Modifier.fillMaxWidth().focusRequester(foco),
            )
        },
        confirmButton = { Button(onClick = ::aceptar) { Text("Aceptar") } },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
    )
}
