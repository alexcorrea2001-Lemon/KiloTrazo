package io.github.alexcorrea2001lemon.kilotrazo.ui.formulario

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaCorta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Dialogo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EstadoVacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.PantallaConBarra

@Composable
fun FormularioMedidasScreen(vm: FormularioMedidasViewModel, alVolver: () -> Unit, alTipos: () -> Unit, alGuardar: (String, Deshacer) -> Unit) {
    val e by vm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        vm.hecho.collect { d -> alGuardar(if (d.creados.isNotEmpty()) "Medidas guardadas" else "Medidas actualizadas", d); alVolver() }
    }
    LifecycleStartEffect(vm) { vm.alVolver(); onStopOrDispose {} }
    PantallaConBarra(
        if (e.id != null) "Corregir medida" else "Apuntar medidas", alVolver,
        acciones = { if (e.id == null) TextButton(onClick = alTipos) { Text("Elegir medidas") } },
        pie = {
            if (e.error != null) Text(e.error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            Button(onClick = { vm.guardar() }, enabled = e.puedeGuardar, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Guardar") }
        },
    ) {
        if (e.cargado && e.campos.isEmpty()) {
            EstadoVacio(Iconos.Medida, "No hay medidas visibles", "Elige cuáles quieres apuntar o crea una propia.", accion = "Elegir medidas", alPulsar = alTipos)
        }
        e.campos.forEachIndexed { i, c ->
            OutlinedTextField(
                c.texto, { vm.escribir(c.tipoId, it) }, singleLine = true, isError = c.error != null,
                label = { Text(c.nombre) }, suffix = { Text(e.unidad.simbolo) },
                supportingText = when {
                    c.error != null -> { { Text(c.error) } }
                    c.yaGuardada && e.discreto && c.texto.isBlank() -> { { Text("Ya apuntada. Escribe para cambiarla.") } }
                    c.yaGuardada && c.texto.isBlank() -> { { Text("Vacía no se borra. Puedes borrarla desde el historial.") } }
                    c.anterior != null -> { { Text("Anterior: ${c.anterior}") } }
                    else -> null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = if (i == e.campos.lastIndex) ImeAction.Done else ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        SelectorFecha(e.fecha, e.hoy, vm::fecha)
        SelectorHora(e.hora, vm::hora)
        CampoNotas(e.notas, vm::notas)
    }
    if (e.ocupadas.isNotEmpty()) {
        Dialogo(
            onDismissRequest = vm::cerrarAviso,
            title = { Text("Ese día ya tiene medidas") },
            text = { Text("El ${fechaCorta(e.fecha)} ya apuntaste ${e.ocupadas.joinToString(", ") { it.lowercase() }}. Si sustituyes, lo anterior irá a la papelera.") },
            confirmButton = { Button(onClick = { vm.guardar(sustituir = true) }) { Text("Sustituir") } },
            dismissButton = { TextButton(onClick = vm::cerrarAviso) { Text("Cancelar") } },
        )
    }
}
