package io.github.alexcorrea2001lemon.kilotrazo.ui.inicio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.lunesDe
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BarraCabecera
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonOjo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonPrincipal
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EstadoVacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.FilasEsqueleto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.NumeroGrande
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.PantallaTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.RADIO_HOJA
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.fondoTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.Grafica
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import java.time.YearMonth

@Composable
fun InicioScreen(
    vm: InicioViewModel, relleno: PaddingValues, alAjustes: () -> Unit, alPeso: () -> Unit, alAltura: () -> Unit, alDetalle: (String) -> Unit, alCopias: () -> Unit, alPeriodo: (Periodo) -> Unit,
) {
    val u by vm.ui.collectAsStateWithLifecycle()
    LifecycleStartEffect(vm) { vm.alVolver(); onStopOrDispose {} }
    PantallaTrazo(
        relleno,
        barra = {
            BarraCabecera({ Text("KiloTrazo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).semantics { heading() }) }) {
                BotonOjo()
                IconButton(onClick = alAjustes) { Icon(Iconos.Ajustes, "Ajustes") }
            }
        },
        cabecera = {
            if (u.ultimo != null) UltimoPeso(u) { u.ultimoId?.let(alDetalle) } else Spacer(Modifier.fillMaxWidth().height(RADIO_HOJA).fondoTrazo(FORMA_PESO))
            val g = u.grafica
            if (g != null) {
                Column(Modifier.clickable(onClickLabel = "Ver las estadísticas") { alPeriodo(InicioViewModel.ultimosDias(u.hoy).let { Periodo.Fechas(it.start, it.endInclusive) }) }) {
                    Grafica(g, Modifier.padding(start = Espacio.xxl, end = Espacio.xxl, top = Espacio.xl, bottom = Espacio.xxl), alto = 230.dp, interactiva = false)
                }
            } else Spacer(Modifier.height(Espacio.xxl))
        },
        hoja = {
            when {
                u.cargando -> FilasEsqueleto(3)
                u.ultimo == null -> EstadoVacio(Iconos.Peso, "Apunta tu primer peso", "Solo tardas unos segundos. Tus datos se quedan en este móvil.")
                else -> {
                    Resumenes(u, alPeriodo)
                    HorizontalDivider(color = LocalColoresKiloTrazo.current.borde)
                    Altura(u, alAltura)
                }
            }
            if (u.avisoCopia) AvisoCopia(alCopias)
            if (!u.cargando) BotonPrincipal(u.textoBoton, alPulsar = alPeso)
        },
    )
}

/** Sigue a la barra, del mismo color, y termina en redondo. */
private val FORMA_PESO = RoundedCornerShape(bottomStart = RADIO_HOJA, bottomEnd = RADIO_HOJA)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UltimoPeso(u: InicioUi, alDetalle: () -> Unit) {
    val (valor, unidad) = u.ultimo.orEmpty().split(" ").let { it.first() to it.getOrElse(1) { "" } }
    CompositionLocalProvider(LocalContentColor provides LocalColoresKiloTrazo.current.sobreTrazo) {
        Column(
            Modifier.fillMaxWidth().fondoTrazo(FORMA_PESO).padding(start = Espacio.m, end = Espacio.m, bottom = Espacio.m)
                .clip(MaterialTheme.shapes.large).clickable(onClickLabel = "Ver el detalle", onClick = alDetalle).padding(Espacio.m),
        ) {
            Row(Modifier.clearAndSetSemantics { contentDescription = "Último peso: ${u.ultimo}" }, verticalAlignment = Alignment.Bottom) {
                NumeroGrande(valor, 100, Modifier.weight(1f, fill = false))
                Text(" $unidad", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = Espacio.l))
            }
            // Mismo color al subir y al bajar: la app no opina. Si no caben juntos, uno debajo del otro.
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                u.variacion?.let { Text(it, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(end = Espacio.l)) }
                Text(u.fecha, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun AvisoCopia(alCopias: () -> Unit) = Tarjeta(fondo = LocalColoresKiloTrazo.current.avisoFondo) {
    Text("Guarda una copia", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Text("Hace un mes o más que no guardas una copia. Si pierdes el móvil sin ella, perderías tus registros.")
    TextButton(onClick = alCopias) { Text("Guardar una copia") }
}

/** Dos datos, uno al lado del otro; con el texto grande, uno debajo del otro. */
@Composable
private fun Pareja(a: @Composable (Modifier) -> Unit, b: @Composable (Modifier) -> Unit) {
    if (LocalDensity.current.fontScale > 1.3f) Column(verticalArrangement = Arrangement.spacedBy(Espacio.l)) { a(Modifier.fillMaxWidth()); b(Modifier.fillMaxWidth()) }
    else Row(horizontalArrangement = Arrangement.spacedBy(Espacio.l)) { a(Modifier.weight(1f)); b(Modifier.weight(1f)) }
}

@Composable
private fun Resumenes(u: InicioUi, alPeriodo: (Periodo) -> Unit) {
    val semana = u.semana ?: return
    val mes = u.mes ?: return
    Pareja(
        { m -> Dato(semana.titulo, semana.media, semana.diferencia?.let { "$it que la anterior" }, m.clickable(onClickLabel = "Ver las estadísticas") { alPeriodo(Periodo.Semana(lunesDe(u.hoy))) }) },
        { m -> Dato(mes.titulo, mes.media, mes.diferencia?.let { "$it que el anterior" }, m.clickable(onClickLabel = "Ver las estadísticas") { alPeriodo(Periodo.Mes(YearMonth.from(u.hoy))) }) },
    )
}

@Composable
private fun Altura(u: InicioUi, alAltura: () -> Unit) {
    if (u.altura == null) TextButton(onClick = alAltura) { Text("Añade tu altura para ver tu IMC") }
    else Pareja({ m -> Dato("IMC", u.imc.orEmpty(), null, m) }, { m -> Dato("Altura", u.altura, null, m.clickable(onClickLabel = "Cambiar la altura", onClick = alAltura)) })
}

@Composable
private fun Dato(nombre: String, valor: String, detalle: String?, modifier: Modifier) = Column(modifier.heightIn(min = 48.dp).semantics(mergeDescendants = true) {}) {
    Text(nombre, style = MaterialTheme.typography.bodyMedium, color = LocalColoresKiloTrazo.current.textoSuave)
    Text(valor, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
    if (detalle != null) Text(detalle, style = MaterialTheme.typography.bodyMedium)
}
