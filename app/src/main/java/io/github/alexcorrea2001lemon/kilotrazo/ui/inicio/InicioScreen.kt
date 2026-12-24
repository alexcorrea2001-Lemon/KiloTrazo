package io.github.alexcorrea2001lemon.kilotrazo.ui.inicio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Barra
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonOjo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EncabezadoSeccion
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EstadoVacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.FilasEsqueleto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.ValorAnimado
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo

@Composable
fun InicioScreen(
    vm: InicioViewModel, relleno: PaddingValues, alAjustes: () -> Unit, alPeso: () -> Unit, alMedidas: () -> Unit,
    alHistorial: () -> Unit, alDetalle: (String) -> Unit, alCopias: () -> Unit,
) {
    val u by vm.ui.collectAsStateWithLifecycle()
    LifecycleStartEffect(vm) { vm.alVolver(); onStopOrDispose {} }
    Column(Modifier.fillMaxSize().padding(bottom = relleno.calculateBottomPadding())) {
        Barra("KiloTrazo") {
            BotonOjo()
            IconButton(onClick = alAjustes) { Icon(Iconos.Ajustes, "Ajustes") }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Espacio.l).padding(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(Espacio.l),
        ) {
            when {
                u.cargando -> FilasEsqueleto()
                u.ultimo == null -> Tarjeta {
                    EstadoVacio(Iconos.Peso, "Apunta tu primer peso", "Solo tardas unos segundos. Tus datos se quedan en este móvil.", accion = u.textoBoton, alPulsar = alPeso)
                }
                else -> UltimoPeso(u, alPeso) { u.ultimoId?.let(alDetalle) }
            }
            if (u.avisoCopia) {
                Tarjeta(fondo = LocalColoresKiloTrazo.current.avisoFondo) {
                    Text("Guarda una copia", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Hace un mes o más que no guardas una copia. Si pierdes el móvil sin ella, perderías tus registros.")
                    TextButton(onClick = alCopias) { Text("Guardar una copia") }
                }
            }
            if (u.recientes.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
                    EncabezadoSeccion("Últimas mediciones", accion = "Ver todas", alPulsar = alHistorial)
                    Tarjeta(relleno = false) { u.recientes.forEach { r -> Fila(r.fecha, r.valor, r.diferencia) { alDetalle(r.id) } } }
                }
            }
            if (!u.cargando) {
                Column(verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
                    EncabezadoSeccion("Medidas", accion = "Apuntar", alPulsar = alMedidas)
                    Tarjeta(relleno = u.medidas.isEmpty()) {
                        if (u.medidas.isEmpty()) Text("Aún no has apuntado ninguna medida.", color = LocalColoresKiloTrazo.current.textoSuave)
                        u.medidas.forEach { m -> Fila(m.nombre, m.valor, m.fecha) { alDetalle(m.id) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun UltimoPeso(u: InicioUi, alPeso: () -> Unit, alDetalle: () -> Unit) = Tarjeta(fondo = LocalColoresKiloTrazo.current.heroe) {
    val suave = LocalColoresKiloTrazo.current.textoSuave
    Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Ver el detalle", onClick = alDetalle)) {
        Text("Último peso", style = MaterialTheme.typography.labelLarge, color = suave)
        ValorAnimado(u.gramos, u.formato::peso, MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold))
        Text(u.fecha, style = MaterialTheme.typography.bodyMedium, color = suave)
        // Mismo color al subir y al bajar: la app no opina.
        u.variacion?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
    }
    Button(onClick = alPeso, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(u.textoBoton) }
}

@Composable
private fun Fila(titulo: String, valor: String, detalle: String?, alPulsar: () -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(onClick = alPulsar).heightIn(min = 60.dp).padding(horizontal = Espacio.l, vertical = Espacio.s).semantics(mergeDescendants = true) {},
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(titulo, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    Column(horizontalAlignment = Alignment.End) {
        Text(valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (detalle != null) Text(detalle, style = MaterialTheme.typography.bodySmall, color = LocalColoresKiloTrazo.current.textoSuave)
    }
}
