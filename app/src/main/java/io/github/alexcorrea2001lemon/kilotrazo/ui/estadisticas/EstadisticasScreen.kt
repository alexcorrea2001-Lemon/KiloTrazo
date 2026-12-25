package io.github.alexcorrea2001lemon.kilotrazo.ui.estadisticas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.ClasePeriodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Tira
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.agrupar
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.clase
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.OpcionAjuste
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BarraPrincipal
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonOjo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EncabezadoSeccion
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EstadoVacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.FilaDato
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.FilasEsqueleto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.PantallaTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.SelectorPeriodo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.TituloPrincipal
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.degradado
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
        arriba = {
            BarraPrincipal({ if (u.tipos.size > 1) SelectorTipo(u, vm::tipo) else TituloPrincipal("Estadísticas") }) { BotonOjo() }
            if (u.tipos.isNotEmpty()) {
                Clases(u.periodo.clase) { c -> if (c == ClasePeriodo.FECHAS) eligiendo = Eligiendo.FECHAS else vm.clase(c) }
                TituloPeriodo(u, vm::mover) { eligiendo = Eligiendo.PERIODO }
                u.grafica?.let { Grafica(it, Modifier.padding(horizontal = Espacio.xxl).padding(bottom = Espacio.l), alto = 232.dp) }
            }
        },
        abajo = {
            when {
                u.cargando -> FilasEsqueleto()
                u.tipos.isEmpty() -> EstadoVacio(Iconos.Estadisticas, "Aquí verás tu evolución", "Cuando apuntes tu primer peso, aparecerán su gráfica y sus medias.", accion = "Apuntar peso", alPulsar = alPeso)
                else -> {
                    if (u.agrupaciones.size > 1) Agrupaciones(u, vm::agrupar)
                    u.resumen?.let { Resumen(it, u) } ?: Tarjeta { Text("Sin registros en estas fechas.", style = MaterialTheme.typography.bodyLarge, color = LocalColoresKiloTrazo.current.textoSuave) }
                    val elegir = { eligiendo = Eligiendo.COMPARAR }
                    val c = u.comparado
                    if (c != null) Comparacion(u, c, elegir) { vm.compararCon(null) }
                    else Tarjeta(relleno = false) { OpcionAjuste(Iconos.Comparar, "Comparar", textoComparar(u.periodo)) { u.sugerido?.let(vm::compararCon) ?: elegir() } }
                    u.global?.let { Global(it) }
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
        Text(u.tipos.firstOrNull { it.first == u.tipo }?.second.orEmpty(), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold)
        Icon(Iconos.ChevronAbajo, null, tint = LocalColoresKiloTrazo.current.textoSuave)
    }
    DropdownMenu(abierto, { abierto = false }) { u.tipos.forEach { (id, nombre) -> DropdownMenuItem({ Text(nombre, style = MaterialTheme.typography.bodyLarge) }, { alElegir(id); abierto = false }) } }
}

/** Semana, mes, año… El elegido lleva el color del trazo. */
@Composable
private fun Clases(elegida: ClasePeriodo, alElegir: (ClasePeriodo) -> Unit) {
    val c = LocalColoresKiloTrazo.current
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Espacio.l), horizontalArrangement = Arrangement.SpaceBetween) {
        CLASES.forEach { (clase, nombre) ->
            val si = clase == elegida
            Box(Modifier.heightIn(min = 48.dp).clip(CircleShape).selectable(si, role = Role.Tab) { alElegir(clase) }, contentAlignment = Alignment.Center) {
                Text(
                    nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = if (si) c.sobreTrazo else c.textoSuave,
                    modifier = (if (si) Modifier.background(degradado(), CircleShape) else Modifier).padding(horizontal = 14.dp, vertical = Espacio.s),
                )
            }
        }
    }
}

@Composable
private fun TituloPeriodo(u: EstadisticasUi, alMover: (Int) -> Unit, alElegir: () -> Unit) {
    val nombre = when (u.periodo) { is Periodo.Semana -> "Semana"; is Periodo.Mes -> "Mes"; is Periodo.Anio -> "Año"; else -> "Periodo" }
    // «La semana anterior», «el mes anterior»: los dos sirven sin artículo.
    Row(Modifier.fillMaxWidth().padding(horizontal = Espacio.m), verticalAlignment = Alignment.CenterVertically) {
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

private const val LETRA_MAXIMA = 1.3f

/** Cada punto de la gráfica es un día, la media de una semana… Todas las opciones, siempre a la vista. */
@Composable
private fun Agrupaciones(u: EstadisticasUi, alAgrupar: (Agrupacion) -> Unit) {
    val d = LocalDensity.current
    // «Semanas» tiene que caber en un cuarto de la pantalla: la letra crece solo hasta ahí.
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(LETRA_MAXIMA))) {
        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, CircleShape).padding(Espacio.xs).selectableGroup()) {
            u.agrupaciones.forEach { a ->
                val si = a == u.agrupacion
                Box(
                    Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape).then(if (si) Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest) else Modifier).selectable(si, role = Role.RadioButton) { alAgrupar(a) },
                    contentAlignment = Alignment.Center,
                ) { Text(a.nombre(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = if (si) MaterialTheme.colorScheme.onSurface else LocalColoresKiloTrazo.current.textoSuave, maxLines = 1, softWrap = false) }
            }
        }
    }
}

private fun textoComparar(p: Periodo) = when (p) {
    is Periodo.Semana -> "Con otra semana"
    is Periodo.Mes -> "Con otro mes"
    is Periodo.Anio -> "Con otro año"
    else -> "Con las fechas que quieras"
}

private fun enPeriodo(p: Periodo) = when (p) {
    is Periodo.Semana -> "en la semana"
    is Periodo.Mes -> "en el mes"
    is Periodo.Anio -> "en el año"
    Periodo.Todo -> "en total"
    is Periodo.Fechas -> "en esas fechas"
}

private fun cuantos(n: Int) = if (n == 1) "1 registro" else "$n registros"

/** La media, lo que ha cambiado y, en una barra, del más bajo al más alto. El mismo color de un lado a otro: la app no opina. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Resumen(r: ResumenUi, u: EstadisticasUi) = Tarjeta {
    val suave = LocalColoresKiloTrazo.current.textoSuave
    // Si no caben juntos, uno debajo del otro.
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
        Column(Modifier.padding(end = Espacio.l).semantics(mergeDescendants = true) {}) {
            Text("Media de ${cuantos(r.registros)}", style = MaterialTheme.typography.bodyMedium, color = suave)
            val (valor, unidad) = r.media.split(" ").let { it.first() to it.getOrNull(1) }
            Row(Modifier.clearAndSetSemantics { contentDescription = r.media }, verticalAlignment = Alignment.Bottom) {
                Text(valor, style = MaterialTheme.typography.displayMedium.copy(letterSpacing = (-0.02).em), fontWeight = FontWeight.SemiBold)
                if (unidad != null) Text(" $unidad", style = MaterialTheme.typography.titleLarge, color = suave, modifier = Modifier.padding(bottom = 6.dp))
            }
        }
        if (r.cambio != null) Column(Modifier.align(Alignment.Bottom).padding(bottom = 6.dp).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.End) {
            Text(r.cambio, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text(listOfNotNull(r.porcentaje, enPeriodo(u.periodo)).joinToString(" "), style = MaterialTheme.typography.bodyMedium, color = suave)
        }
    }
    if (r.sitioMedia == null) return@Tarjeta
    val c = LocalColoresKiloTrazo.current
    val tarjeta = MaterialTheme.colorScheme.surfaceContainer
    Canvas(Modifier.fillMaxWidth().padding(top = Espacio.m).height(28.dp).clearAndSetSemantics {}) {
        val alto = 10.dp.toPx()
        drawRoundRect(Brush.horizontalGradient(listOf(c.trazoInicio, c.trazoFin)), Offset(0f, center.y - alto / 2), Size(size.width, alto), CornerRadius(alto / 2))
        val radio = 13.dp.toPx()
        val p = Offset(radio + (size.width - radio * 2) * r.sitioMedia, center.y)
        drawCircle(c.marcador, radio, p); drawCircle(tarjeta, radio - 2.5.dp.toPx(), p); drawCircle(c.marcador, radio - 6.5.dp.toPx(), p)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Espacio.m)) {
        Extremo(r.minimo, "Más bajo, ${r.minimoFecha}", Alignment.Start)
        Extremo(r.maximo, "Más alto, ${r.maximoFecha}", Alignment.End)
    }
}

@Composable
private fun RowScope.Extremo(valor: String, texto: String, lado: Alignment.Horizontal) = Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, horizontalAlignment = lado) {
    Text(valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Text(texto, style = MaterialTheme.typography.bodyMedium, color = LocalColoresKiloTrazo.current.textoSuave, textAlign = if (lado == Alignment.End) TextAlign.End else TextAlign.Start)
}

/** Dos épocas, una encima de la otra y con la misma escala. */
@Composable
private fun Comparacion(u: EstadisticasUi, c: ComparacionUi, alElegir: () -> Unit, alQuitar: () -> Unit) = Tarjeta {
    EncabezadoSeccion("Comparación", accion = "Cambiar", alPulsar = alElegir)
    val a = u.resumen
    val b = c.otro
    if (a == null || b == null || c.tiras == null) Text("Sin registros en «${if (b == null) c.titulo else u.titulo}».", style = MaterialTheme.typography.bodyLarge) else {
        val t = LocalColoresKiloTrazo.current
        Epoca(u.titulo, a, c.tiras.first, listOf(t.trazoInicio, t.trazoFin))
        Epoca(c.titulo, b, c.tiras.second, MaterialTheme.colorScheme.outline.let { listOf(it, it) })
        c.diferenciaMedia?.let { FilaDato("Entre las medias", it) }
    }
    TextButton(onClick = alQuitar, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Dejar de comparar") }
}

@Composable
private fun Epoca(titulo: String, r: ResumenUi, t: Tira, colores: List<Color>) = Column(Modifier.fillMaxWidth().padding(bottom = Espacio.m).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
    val suave = LocalColoresKiloTrazo.current.textoSuave
    val marca = LocalColoresKiloTrazo.current.marcador
    val fondo = MaterialTheme.colorScheme.surfaceContainerHighest
    val tarjeta = MaterialTheme.colorScheme.surfaceContainer
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
        Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text("media", style = MaterialTheme.typography.bodyMedium, color = suave)
        Text(r.media, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
    Canvas(Modifier.fillMaxWidth().height(22.dp).clearAndSetSemantics {}) {
        val alto = 10.dp.toPx()
        val radio = CornerRadius(alto / 2)
        drawRoundRect(fondo, Offset(0f, center.y - alto / 2), Size(size.width, alto), radio)
        // Con un solo peso sería un punto sin barra: se le da el ancho justo para que se vea.
        val desde = t.desde * size.width - alto / 2
        drawRoundRect(Brush.horizontalGradient(colores), Offset(desde, center.y - alto / 2), Size(t.hasta * size.width + alto / 2 - desde, alto), radio)
        Offset(t.media * size.width, center.y).let { drawCircle(tarjeta, 10.dp.toPx(), it); drawCircle(marca, 6.dp.toPx(), it) }
    }
    Text(if (r.registros == 1) "1 registro" else "de ${r.minimo.substringBefore(' ')} a ${r.maximo}, ${cuantos(r.registros)}", style = MaterialTheme.typography.bodyMedium, color = suave)
}

@Composable
private fun Global(g: GlobalUi) = Tarjeta(relleno = false) {
    OpcionAjuste(Iconos.Hora, "Desde el primer peso", "Del ${g.primeraFecha} al ${g.ultimaFecha}", final = {
        Column(horizontalAlignment = Alignment.End) {
            Text(g.desdeInicio, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(g.porcentaje, style = MaterialTheme.typography.bodyMedium, color = LocalColoresKiloTrazo.current.textoSuave)
        }
    })
}
