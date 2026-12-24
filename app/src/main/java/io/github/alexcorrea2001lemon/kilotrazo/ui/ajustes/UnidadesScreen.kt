package io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.formato
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio

@Composable
fun UnidadesScreen(vm: AjustesViewModel, alVolver: () -> Unit, alAltura: () -> Unit) = PantallaAjustes("Unidades y altura", alVolver, conOjo = true) {
    val a by vm.ajustes.collectAsStateWithLifecycle()
    Tarjeta(relleno = false) {
        OpcionAjuste(Iconos.Medida, "Tu altura", a.altura?.let { a.formato().altura(it) } ?: "Añádela para ver tu IMC", alPulsar = alAltura)
    }
    Tarjeta {
        Fila("Peso") { UnidadPeso.entries.forEach { u -> FilterChip(a.unidadPeso == u, { vm.unidadPeso(u) }, { Text(u.simbolo) }) } }
        Fila("Altura") { UnidadLongitud.entries.forEach { u -> FilterChip(a.unidadLongitud == u, { vm.unidadLongitud(u) }, { Text(u.nombre) }) } }
    }
    NotaAjuste("Cambiar de unidad no modifica lo que ya has apuntado.")
}

@Composable
private fun Fila(titulo: String, opciones: @Composable () -> Unit) = Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
    Text(titulo, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    opciones()
}
