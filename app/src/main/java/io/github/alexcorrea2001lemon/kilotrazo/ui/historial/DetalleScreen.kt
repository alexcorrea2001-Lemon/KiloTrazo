package io.github.alexcorrea2001lemon.kilotrazo.ui.historial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonOjo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EncabezadoSeccion
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.PantallaConBarra
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import kotlinx.coroutines.launch

@Composable
fun DetalleScreen(vm: DetalleViewModel, alVolver: () -> Unit, alEditar: () -> Unit, alBorrar: (String, Deshacer) -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val alcance = rememberCoroutineScope()
    var visto by remember { mutableStateOf(false) }
    LaunchedEffect(ui) { if (ui != null) visto = true else if (visto) alVolver() }
    val u = ui
    val suave = LocalColoresKiloTrazo.current.textoSuave
    PantallaConBarra(
        u?.nombre.orEmpty(), alVolver, acciones = { BotonOjo() },
        pie = if (u == null) null else {
            {
                Row(horizontalArrangement = Arrangement.spacedBy(Espacio.m)) {
                    OutlinedButton(onClick = { alcance.launch { alBorrar("${u.nombre} en la papelera", vm.borrar()) } }, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) { Text("Borrar") }
                    Button(onClick = { alEditar() }, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) { Text("Corregir") }
                }
            }
        },
    ) {
        if (u == null) return@PantallaConBarra
        Tarjeta(fondo = LocalColoresKiloTrazo.current.heroe) {
            Text(u.valor, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text(listOfNotNull(u.fecha, u.hora).joinToString(", "), color = suave)
            u.variacion?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
            u.imc?.let { Text("IMC $it", style = MaterialTheme.typography.titleMedium) }
        }
        if (u.notas.isNotBlank()) {
            EncabezadoSeccion("Notas")
            Tarjeta { Text(u.notas, style = MaterialTheme.typography.bodyLarge) }
        }
        EncabezadoSeccion("Cambios")
        Tarjeta {
            u.cambios.forEach { c ->
                Column(Modifier.fillMaxWidth()) {
                    Text(c.texto, style = MaterialTheme.typography.bodyMedium)
                    Text(c.cuando, style = MaterialTheme.typography.bodySmall, color = suave)
                }
            }
        }
    }
}
