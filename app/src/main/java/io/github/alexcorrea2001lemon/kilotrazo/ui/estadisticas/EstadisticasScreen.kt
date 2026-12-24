package io.github.alexcorrea2001lemon.kilotrazo.ui.estadisticas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.ClasePeriodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.clase
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BarraCabecera
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonOjo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EncabezadoSeccion
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EstadoVacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.FilasEsqueleto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.PantallaTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.SelectorPeriodo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.TituloCabecera
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.Grafica
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo

private val CLASES = listOf(ClasePeriodo.SEMANA to "Semana", ClasePeriodo.MES to "Mes", ClasePeriodo.ANIO to "Año", ClasePeriodo.TODO to "Todo", ClasePeriodo.FECHAS to "Fechas")
private fun Agrupacion.nombre() = when (this) { Agrupacion.DIA -> "Días"; Agrupacion.SEMANA -> "Semanas"; Agrupacion.MES -> "Meses"; Agrupacion.ANIO -> "Años" }

/** Qué se está eligiendo en el panel: el periodo que se mira o el otro con el que se compara. */
private enum class Eligiendo { NADA, PERIODO, FECHAS, COMPARAR }

@Composable
fun EstadisticasScreen(vm: EstadisticasViewModel, relleno: PaddingValues, alPeso: () -> Unit) {
    val u by vm.ui.collectAsStateWithLifecycle()
    LifecycleStartEffect(vm) { vm.alVolver(); onStopOrDispose {} }
    var eligiendo by rememberSaveable { mutableStateOf(Eligiendo.NADA) }
    PantallaTrazo(
        relleno,
        cabecera = {
            BarraCabecera({ if (u.tipos.size > 1) SelectorTipo(u, vm::tipo) else TituloCabecera("Estadísticas") }) { BotonOjo() }
            if (u.tipos.isNotEmpty()) {
                Clases(u.periodo.clase) { c -> if (c == ClasePeriodo.FECHAS) eligiendo = Eligiendo.FECHAS else vm.clase(c) }
                u.grafica?.let { Grafica(it, Modifier.padding(horizontal = Espacio.xxl, vertical = Espacio.m), alto = 220.dp) }
            } else Spacer(Modifier.height(Espacio.l))
        },
        hoja = {
            when {
                u.cargando -> FilasEsqueleto()
                u.tipos.isEmpty() -> EstadoVacio(Iconos.Estadisticas, "Aquí verás tu evolución", "Cuando apuntes tu primer peso, aparecerán su gráfica y sus medias.", accion = "Apuntar peso", alPulsar = alPeso)
                else -> {
                    TituloPeriodo(u, vm::mover) { eligiendo = Eligiendo.PERIODO }
                    u.resumen?.let { Resumen(it) } ?: Text("Sin registros en estas fechas.", style = MaterialTheme.typography.bodyLarge, color = LocalColoresKiloTrazo.current.textoSuave)
                    if (u.agrupaciones.size > 1) VerPor(u, vm::agrupar)
                    HorizontalDivider(color = LocalColoresKiloTrazo.current.borde)
                    Comparacion(u, alElegir = { eligiendo = Eligiendo.COMPARAR }, alQuitar = { vm.compararCon(null) })
                    u.global?.let { HorizontalDivider(color = LocalColoresKiloTrazo.current.borde); Global(it) }
                }
            }
        },
    )
    val cerrar = { eligiendo = Eligiendo.NADA }
    val clase = if (eligiendo == Eligiendo.FECHAS) ClasePeriodo.FECHAS else u.periodo.clase
    if (eligiendo != Eligiendo.NADA && u.tipos.isNotEmpty()) SelectorPeriodo(clase, u.comparado?.periodo.takeIf { eligiendo == Eligiendo.COMPARAR } ?: u.periodo, u.primero, u.hoy, cerrar) {
        if (eligiendo == Eligiendo.COMPARAR) vm.compararCon(it) else vm.periodo(it)
        cerrar()
    }
}

/** «Peso ⌄»: con la altura puesta también se puede mirar el IMC. */
@Composable
private fun RowScope.SelectorTipo(u: EstadisticasUi, alElegir: (String) -> Unit) = Box(Modifier.weight(1f)) {
    var abierto by remember { mutableStateOf(false) }
    Row(
        Modifier.clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClickLabel = "Elegir entre peso e IMC") { abierto = true }.heightIn(min = 48.dp).semantics { heading() },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.xs),
    ) {
        Text(u.tipos.firstOrNull { it.first == u.tipo }?.second.orEmpty(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Icon(Iconos.ChevronAbajo, null)
    }
    DropdownMenu(abierto, { abierto = false }) { u.tipos.forEach { (id, nombre) -> DropdownMenuItem({ Text(nombre, style = MaterialTheme.typography.bodyLarge) }, { alElegir(id); abierto = false }) } }
}

/** Semana, mes, año… El elegido va subrayado con el trazo. */
@Composable
private fun Clases(elegida: ClasePeriodo, alElegir: (ClasePeriodo) -> Unit) {
    val c = LocalColoresKiloTrazo.current
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Espacio.l)) {
        CLASES.forEach { (clase, nombre) ->
            val si = clase == elegida
            Box(Modifier.width(IntrinsicSize.Max).heightIn(min = 48.dp).clip(MaterialTheme.shapes.small).selectable(si, role = Role.Tab) { alElegir(clase) }.padding(horizontal = Espacio.s), contentAlignment = Alignment.Center) {
                Text(nombre, style = MaterialTheme.typography.titleMedium, fontWeight = if (si) FontWeight.SemiBold else FontWeight.Medium, color = if (si) c.sobreCabecera else c.cabeceraSuave)
                if (si) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp).fillMaxWidth().height(4.dp).background(c.accion, CircleShape))
            }
        }
    }
}

@Composable
private fun TituloPeriodo(u: EstadisticasUi, alMover: (Int) -> Unit, alElegir: () -> Unit) {
    val nombre = when (u.periodo) { is Periodo.Semana -> "Semana"; is Periodo.Mes -> "Mes"; is Periodo.Anio -> "Año"; else -> "Periodo" }
    // «La semana anterior», «el mes anterior»: los dos sirven sin artículo.
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val conFlechas = u.periodo != Periodo.Todo
        if (conFlechas) IconButton(onClick = { alMover(-1) }, enabled = u.hayAnterior) { Icon(Iconos.ChevronIzq, "$nombre anterior") }
        if (conFlechas) {
            TextButton(onClick = alElegir, modifier = Modifier.weight(1f)) { TextoTitulo(u.titulo) }
        } else {
            Box(Modifier.weight(1f).heightIn(min = 48.dp), contentAlignment = Alignment.Center) { TextoTitulo("Todos tus registros") }
        }
        if (conFlechas) IconButton(onClick = { alMover(1) }, enabled = u.haySiguiente) { Icon(Iconos.ChevronDer, "$nombre siguiente") }
    }
}

@Composable
private fun TextoTitulo(texto: String) = Text(
    texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
    color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() },
)

@Composable
private fun VerPor(u: EstadisticasUi, alAgrupar: (Agrupacion) -> Unit) = Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
    Text("Ver por", style = MaterialTheme.typography.bodyLarge, color = LocalColoresKiloTrazo.current.textoSuave)
    u.agrupaciones.forEach { a -> FilterChip(a == u.agrupacion, { alAgrupar(a) }, { Text(a.nombre()) }) }
}

@Composable
private fun Resumen(r: ResumenUi) {
    val suave = LocalColoresKiloTrazo.current.textoSuave
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(r.media, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Medium)
        Text(if (r.registros == 1) "de media, con 1 registro" else "de media, con ${r.registros} registros", style = MaterialTheme.typography.bodyLarge, color = suave)
    }
    val datos = listOfNotNull(Triple("Mínimo", r.minimo, r.minimoFecha), Triple("Máximo", r.maximo, r.maximoFecha), r.cambio?.let { Triple("Cambio", it, "del primero al último") })
    // Con la letra grande no caben tres en fila.
    if (LocalDensity.current.fontScale > 1.15f) Column(verticalArrangement = Arrangement.spacedBy(Espacio.m)) { datos.forEach { (n, v, d) -> Dato(n, v, d) } }
    else Row(horizontalArrangement = Arrangement.spacedBy(Espacio.m)) {
        datos.forEach { (n, v, d) ->
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                Text(n, style = MaterialTheme.typography.bodyMedium, color = suave)
                Text(v, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(d, style = MaterialTheme.typography.bodyMedium, color = suave)
            }
        }
    }
}

@Composable
private fun Dato(nombre: String, valor: String, detalle: String?) = Row(Modifier.fillMaxWidth().heightIn(min = 40.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) {
        Text(nombre, style = MaterialTheme.typography.bodyLarge)
        if (detalle != null) Text(detalle, style = MaterialTheme.typography.bodyMedium, color = LocalColoresKiloTrazo.current.textoSuave)
    }
    Text(valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun Comparacion(u: EstadisticasUi, alElegir: () -> Unit, alQuitar: () -> Unit) {
    val c = u.comparado
    Column(verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
        EncabezadoSeccion("Comparación", accion = if (c == null) "Elegir fechas" else "Comparar con otro", alPulsar = alElegir)
        if (c == null) Text("Elige unas fechas para compararlas con todos tus registros.", style = MaterialTheme.typography.bodyMedium, color = LocalColoresKiloTrazo.current.textoSuave, modifier = Modifier.padding(horizontal = Espacio.xs))
        else Column(verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
            val a = u.resumen
            val b = c.otro
            // Con uno de los dos vacío no hay nada que comparar: una tabla de guiones solo estorba.
            if (a == null || b == null) Text("Sin registros en «${if (b == null) c.titulo else u.titulo}».", style = MaterialTheme.typography.bodyMedium) else {
                FilaComparada("", u.titulo, c.titulo, titulo = true)
                HorizontalDivider(color = LocalColoresKiloTrazo.current.borde)
                FilaComparada("Media", a.media, b.media)
                FilaComparada("Mínimo", a.minimo, b.minimo)
                FilaComparada("Máximo", a.maximo, b.maximo)
                FilaComparada("Cambio", a.cambio, b.cambio)
                FilaComparada("Registros", "${a.registros}", "${b.registros}")
                if (c.diferenciaMedia != null) Text("Diferencia entre las medias: ${c.diferenciaMedia}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = Espacio.xs))
            }
            if (c.elegido) TextButton(onClick = alQuitar) { Text(if (u.periodo == Periodo.Todo) "Quitar la comparación" else "Comparar con el anterior") }
        }
    }
}

@Composable
private fun FilaComparada(nombre: String, a: String?, b: String?, titulo: Boolean = false) = Row(
    Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.s),
) {
    val estilo = if (titulo) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyLarge
    val color = if (titulo) LocalColoresKiloTrazo.current.textoSuave else MaterialTheme.colorScheme.onSurface
    Text(nombre, style = MaterialTheme.typography.bodyMedium, color = LocalColoresKiloTrazo.current.textoSuave, modifier = Modifier.weight(0.8f))
    listOf(a, b).forEach { Text(it ?: "–", style = estilo, color = color, textAlign = TextAlign.End, modifier = Modifier.weight(1f)) }
}

@Composable
private fun Global(g: GlobalUi) = Column(verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
    EncabezadoSeccion("Desde el primer registro")
    Dato("Diferencia", g.desdeInicio, "desde el ${g.primeraFecha}")
    Dato("En porcentaje", g.porcentaje, null)
    if (g.respectoAyer != null) Dato("Hoy respecto a ayer", g.respectoAyer, null)
}
