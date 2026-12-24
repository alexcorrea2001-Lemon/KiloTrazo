package io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.AccionPanel
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.CabeceraPanel
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Panel
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.DialogoNombre
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio

private const val NUEVA = "nueva"

@Composable
fun TiposMedidaScreen(vm: TiposMedidaViewModel, ajustesVm: AjustesViewModel, alVolver: () -> Unit) {
    val tipos by vm.tipos.collectAsStateWithLifecycle()
    val a by ajustesVm.ajustes.collectAsStateWithLifecycle()
    var mensaje by rememberSaveable { mutableStateOf<String?>(null) }
    var abierto by rememberSaveable { mutableStateOf<String?>(null) }
    var nombrando by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { vm.mensaje.collect { mensaje = it } }
    PantallaAjustes("Medidas y unidades", alVolver) {
        TituloAjustes("Unidades")
        Tarjeta {
            FilaUnidades("Peso") { UnidadPeso.entries.forEach { u -> FilterChip(a.unidadPeso == u, { ajustesVm.unidadPeso(u) }, { Text(u.simbolo) }) } }
            FilaUnidades("Medidas") { UnidadLongitud.entries.forEach { u -> FilterChip(a.unidadLongitud == u, { ajustesVm.unidadLongitud(u) }, { Text(u.simbolo) }) } }
        }
        NotaAjuste("Cambiar de unidad no modifica lo que ya has apuntado.")
        TituloAjustes("Qué quieres medir")
        Tarjeta(relleno = false) {
            tipos.forEachIndexed { i, t ->
                Row(
                    Modifier.fillMaxWidth().clickable(onClickLabel = "Opciones") { mensaje = null; abierto = t.id }.heightIn(min = 56.dp).padding(start = Espacio.l, end = Espacio.m),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(t.nombre, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = { vm.mover(t.id, -1) }, enabled = i > 0) { Icon(Iconos.FlechaAbajo, "Subir ${t.nombre}", Modifier.rotate(180f)) }
                    IconButton(onClick = { vm.mover(t.id, 1) }, enabled = i < tipos.lastIndex) { Icon(Iconos.FlechaAbajo, "Bajar ${t.nombre}") }
                    Switch(t.visible, { vm.mostrar(t.id, it) }, Modifier.semantics { contentDescription = "Mostrar ${t.nombre}" })
                }
                if (i < tipos.lastIndex) Linea()
            }
        }
        mensaje?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        OutlinedButton(onClick = { mensaje = null; nombrando = NUEVA }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Añadir otra medida") }
        NotaAjuste("Las que ocultes dejan de salir al apuntar, pero sus registros siguen en el historial.")
    }
    val elegido = tipos.firstOrNull { it.id == abierto }
    if (elegido != null) {
        Panel(alCerrar = { abierto = null }) {
            CabeceraPanel({ Icon(Iconos.Medida, null) }, elegido.nombre)
            AccionPanel(Iconos.Lapiz, "Cambiar el nombre") { nombrando = elegido.id; abierto = null }
            AccionPanel(Iconos.Papelera, "Borrar esta medida") { vm.borrar(elegido.id); abierto = null }
        }
    }
    nombrando?.let { id ->
        DialogoNombre(if (id == NUEVA) "Nueva medida" else "Cambiar el nombre", tipos.firstOrNull { it.id == id }?.nombre.orEmpty(), alCerrar = { nombrando = null }) { n ->
            if (id == NUEVA) vm.crear(n) else vm.renombrar(id, n)
            nombrando = null
        }
    }
}

@Composable
private fun FilaUnidades(titulo: String, opciones: @Composable () -> Unit) = Row(
    Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.s),
) {
    Text(titulo, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    opciones()
}
