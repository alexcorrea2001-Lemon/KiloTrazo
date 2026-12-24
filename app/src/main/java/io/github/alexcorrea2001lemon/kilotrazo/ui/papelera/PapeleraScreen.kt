package io.github.alexcorrea2001lemon.kilotrazo.ui.papelera

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DIAS_PAPELERA
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Dialogo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EstadoVacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.FilasEsqueleto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.PantallaConBarra
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo

private const val TODO = "todo"

@Composable
fun PapeleraScreen(vm: PapeleraViewModel, alVolver: () -> Unit) {
    val u by vm.ui.collectAsStateWithLifecycle()
    /** Id de lo que se va a eliminar para siempre, o TODO. */
    var eliminando by rememberSaveable { mutableStateOf<String?>(null) }
    val suave = LocalColoresKiloTrazo.current.textoSuave
    PantallaConBarra("Papelera", alVolver, acciones = { if (u.filas.isNotEmpty()) TextButton(onClick = { eliminando = TODO }) { Text("Vaciar") } }) {
        when {
            u.cargando -> FilasEsqueleto(3)
            u.filas.isEmpty() -> EstadoVacio(Iconos.Papelera, "La papelera está vacía", "Lo que borres se queda aquí $DIAS_PAPELERA días por si quieres recuperarlo.")
            else -> Text("Cada registro se elimina para siempre a los $DIAS_PAPELERA días.", style = MaterialTheme.typography.bodyMedium, color = suave)
        }
        u.filas.forEach { f ->
            Tarjeta {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${f.nombre} · ${f.fecha}", style = MaterialTheme.typography.bodyLarge)
                        Text(if (f.diasRestantes == 1) "Queda 1 día" else "Quedan ${f.diasRestantes} días", style = MaterialTheme.typography.bodySmall, color = suave)
                    }
                    Text(f.valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
                    TextButton(onClick = { vm.recuperar(f.id) }) { Text("Recuperar") }
                    TextButton(onClick = { eliminando = f.id }) { Text("Eliminar") }
                }
            }
        }
    }
    u.ocupado?.let { id ->
        Dialogo(
            onDismissRequest = vm::cerrarAviso,
            title = { Text("Ese día ya tiene otro registro") },
            text = { Text("Si recuperas este, el que hay ahora irá a la papelera.") },
            confirmButton = { Button(onClick = { vm.recuperar(id, sustituir = true) }) { Text("Cambiar uno por otro") } },
            dismissButton = { TextButton(onClick = vm::cerrarAviso) { Text("Cancelar") } },
        )
    }
    eliminando?.let { id ->
        Dialogo(
            onDismissRequest = { eliminando = null },
            title = { Text(if (id == TODO) "¿Vaciar la papelera?" else "¿Eliminar para siempre?") },
            text = { Text("No se podrá recuperar.") },
            confirmButton = { Button(onClick = { if (id == TODO) vm.vaciar() else vm.eliminar(id); eliminando = null }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { eliminando = null }) { Text("Cancelar") } },
        )
    }
}
