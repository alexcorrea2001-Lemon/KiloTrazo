package io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.ImagenLogo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Acento
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.FormaTarjetas
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Logo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.ModoAcento
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.TamanoTexto
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Tema
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.TipoLetra

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AparienciaScreen(vm: AjustesViewModel, alVolver: () -> Unit) {
    val a by vm.ajustes.collectAsStateWithLifecycle()
    var eligiendoColor by rememberSaveable { mutableStateOf(false) }
    PantallaAjustes("Apariencia", alVolver) {
        Grupo("Tema") { Tema.entries.forEach { t -> FilterChip(a.tema == t, { vm.tema(t) }, { Text(t.nombre) }) } }
        Grupo("Color") {
            Acento.entries.forEach { c -> Circulo(c.color, a.modoAcento == ModoAcento.PALETA && a.acento == c, c.nombre) { vm.acento(c) } }
            Circulo(Color(a.acentoPersonalizado), a.modoAcento == ModoAcento.PERSONALIZADO, "Color propio", Iconos.Paleta) { eligiendoColor = true }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                FilterChip(a.modoAcento == ModoAcento.FONDO_PANTALLA, { vm.acentoFondo() }, { Text("Los de tu fondo de pantalla") })
            }
        }
        TituloAjustes("Icono de la app")
        Tarjeta {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
                Logo.entries.forEach { l ->
                    val elegido = a.icono == l
                    Column(
                        Modifier.weight(1f).clip(MaterialTheme.shapes.medium)
                            .background(if (elegido) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                            .selectable(elegido, role = Role.RadioButton) { vm.icono(l) }.padding(Espacio.s),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Espacio.s),
                    ) {
                        ImagenLogo(l, Modifier.size(64.dp))
                        Text(l.nombre, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        NotaAjuste("El icono cambia al salir de la app. Algunos móviles tardan un poco en mostrarlo.")
        Grupo("Tamaño del texto") { TamanoTexto.entries.forEach { t -> FilterChip(a.tamanoTexto == t, { vm.tamano(t) }, { Text(t.nombre) }) } }
        Grupo("Tipo de letra") { TipoLetra.entries.forEach { l -> FilterChip(a.letra == l, { vm.letra(l) }, { Text(l.nombre) }) } }
        Grupo("Tarjetas") { FormaTarjetas.entries.forEach { f -> FilterChip(a.formaTarjetas == f, { vm.formaTarjetas(f) }, { Text(f.nombre) }) } }
        Tarjeta(relleno = false) {
            OpcionInterruptor(Iconos.Paleta, "Fondo con tu color", "Un toque del color en el fondo y las tarjetas", a.tinteFondo) { vm.tinteFondo(it) }
            Linea()
            OpcionInterruptor(Iconos.Historial, "Listas compactas", "Caben más registros en la pantalla", a.compacto) { vm.compacto(it) }
            Linea()
            OpcionInterruptor(Iconos.Aviso, "Vibración", "Al escribir y al confirmar", a.vibracion) { vm.vibracion(it) }
        }
    }
    if (eligiendoColor) {
        DialogoColorPersonalizado(Color(a.acentoPersonalizado), alCerrar = { eligiendoColor = false }) { c ->
            vm.acentoPersonalizado(c.toArgb().toLong() and 0xFFFFFFFFL)
            eligiendoColor = false
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.Grupo(titulo: String, opciones: @Composable () -> Unit) {
    TituloAjustes(titulo)
    Tarjeta { FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.s), verticalArrangement = Arrangement.spacedBy(Espacio.xs)) { opciones() } }
}

/** Zona pulsable de 48 dp con el color dentro. */
@Composable
private fun Circulo(color: Color, elegido: Boolean, nombre: String, icono: androidx.compose.ui.graphics.vector.ImageVector? = null, alPulsar: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).selectable(elegido, role = Role.RadioButton, onClick = alPulsar).semantics { contentDescription = nombre }
            .border(if (elegido) 3.dp else 0.dp, if (elegido) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(36.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
            val marca = if (elegido) Iconos.Check else icono
            if (marca != null) Icon(marca, null, Modifier.size(20.dp), tint = if (color.luminance() > 0.4f) Color(0xFF16121F) else Color.White)
        }
    }
}
