package io.github.alexcorrea2001lemon.kilotrazo.ui.calendario

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.DiaUi
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.nombreMes
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EstadoMes
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.CabeceraCalendario
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.DiasDelMes
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.FilasEsqueleto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.NumeroDia
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.NumeroGrande
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.PRIMER_MES
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.RADIO_PANEL
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.degradado
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.fondoTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.rememberEstadoMes
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.FichaPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalPreferenciasUi
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Por debajo de este alto, el mes se desplaza con lo demás: fijo no dejaría sitio. */
private val ALTO_FIJO = 640.dp
/** Desde este ancho, el mes va a la izquierda y los pesos a la derecha. */
private const val ANCHO_DOS_COLUMNAS = 840
private const val LETRA_PESO = 68

/** Arriba, sobre el color del trazo, el mes, que no se mueve de su sitio; debajo, el día elegido y los demás pesos del mes. Al tocar el mes se ve el año entero. */
@Composable
fun CalendarioScreen(vm: CalendarioViewModel, relleno: PaddingValues, alPeso: (String?, LocalDate) -> Unit, alDetalle: (String) -> Unit) {
    // El valor, y no el estado: leído solo dentro de BoxWithConstraints, si cambia justo mientras se mide, no se vuelve a pintar.
    val u = vm.ui.collectAsStateWithLifecycle().value
    LifecycleStartEffect(vm) { vm.alVolver(); onStopOrDispose {} }
    /** null: se ven los días. */
    var anio by rememberSaveable { mutableStateOf<Int?>(null) }
    BackHandler(anio != null) { anio = null }
    val ancha = LocalConfiguration.current.screenWidthDp >= ANCHO_DOS_COLUMNAS
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        if (u.cargando) FilasEsqueleto(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().padding(Espacio.l))
        else BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(bottom = relleno.calculateBottomPadding())) {
            val estado = rememberEstadoMes(u.mes, u.hoy)
            val alcance = rememberCoroutineScope()
            val mes: @Composable () -> Unit = { Mes(u, vm, estado, anio, ancha) { anio = it } }
            val alPie = if (relleno.calculateBottomPadding() == 0.dp) Modifier.navigationBarsPadding() else Modifier
            val datos: @Composable () -> Unit = {
                Column(alPie.fillMaxWidth().padding(Espacio.l), verticalArrangement = Arrangement.spacedBy(Espacio.m)) {
                    val a = anio
                    if (a != null) Anio(a, u) { m -> vm.verMes(m); anio = null; alcance.launch { estado.saltar(m) } } else Datos(u, alPeso, alDetalle)
                }
            }
            // Detrás de la hora siempre sigue el color, aunque lo de abajo se desplace.
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().fondoTrazo().statusBarsPadding())
                val fijo = this@BoxWithConstraints.maxHeight >= ALTO_FIJO * LocalDensity.current.fontScale.coerceIn(1f, 1.3f)
                when {
                    ancha -> Row(Modifier.weight(1f)) {
                        Box(Modifier.weight(1.1f).fillMaxHeight().fondoTrazo().verticalScroll(rememberScrollState())) { mes() }
                        Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) { datos() }
                    }
                    fijo -> { mes(); Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) { datos() } }
                    else -> Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { mes(); datos() }
                }
            }
        }
    }
}

/** El bloque de color. Todo lo que lleva va en la tinta del trazo, que se lee con cualquier color. */
@Composable
private fun Mes(u: CalendarioUi, vm: CalendarioViewModel, estado: EstadoMes, anio: Int?, ancha: Boolean, alAnio: (Int?) -> Unit) {
    val c = LocalColoresKiloTrazo.current
    val alcance = rememberCoroutineScope()
    val mesDeHoy = YearMonth.from(u.hoy)
    // Quien manda es el paginador: aquí solo se avisa del mes en el que se para. Hacerlo también al revés devolvía al mes
    // de antes al pulsar la flecha varias veces seguidas.
    LaunchedEffect(estado) { snapshotFlow { estado.parado }.drop(1).collect(vm::verMes) }
    // Si cambia el mes con la app abierta en el de hoy, se pasa al nuevo.
    var mesAntes by remember { mutableStateOf(mesDeHoy) }
    LaunchedEffect(mesDeHoy) { if (mesDeHoy != mesAntes) { if (estado.mes == mesAntes) estado.saltar(mesDeHoy); mesAntes = mesDeHoy } }
    val forma = if (ancha) Modifier else Modifier.fondoTrazo(RoundedCornerShape(bottomStart = RADIO_PANEL, bottomEnd = RADIO_PANEL))
    CompositionLocalProvider(LocalContentColor provides c.sobreTrazo) {
        Column(forma.fillMaxWidth().padding(start = Espacio.l, end = Espacio.l, top = Espacio.xs, bottom = Espacio.m)) {
            val estilo = MaterialTheme.typography.headlineMedium
            if (anio != null) {
                CabeceraCalendario("$anio", "Volver a los días", { alAnio(null) }, "Año", if (anio > PRIMER_MES.year) { { alAnio(anio - 1) } } else null, if (anio < mesDeHoy.year) { { alAnio(anio + 1) } } else null, estilo = estilo)
                return@Column
            }
            CabeceraCalendario(
                nombreMes(estado.mes), "Ver el año entero", { alAnio(estado.mes.year) }, "Mes",
                if (estado.destino > PRIMER_MES) { { alcance.launch { estado.ir(estado.destino.minusMonths(1)) } } } else null,
                if (estado.mes < mesDeHoy) { { alcance.launch { estado.ir(minOf(estado.destino.plusMonths(1), mesDeHoy)) } } } else null, estilo = estilo,
            ) { if (estado.mes != mesDeHoy) TextButton(onClick = { vm.elegir(u.hoy); alcance.launch { estado.ir(mesDeHoy) } }, colors = ButtonDefaults.textButtonColors(contentColor = c.sobreTrazo)) { Text("Hoy") } }
            DiasDelMes(estado, u.elegido.fecha, u.hoy, u.conPeso, vm::elegir, suave = c.sobreTrazo) { d, elegido -> Dia(d, elegido) }
        }
    }
}

/** Con peso, un círculo oscuro; el elegido, blanco con borde, para que se distinga también sobre un color claro; hoy, solo el borde. */
@Composable
private fun Dia(d: DiaUi, elegido: Boolean) {
    val tinta = LocalColoresKiloTrazo.current.sobreTrazo
    val fondo = when {
        elegido -> Modifier.background(Color.White, CircleShape).border(3.dp, tinta, CircleShape)
        d.conPeso -> Modifier.background(tinta, CircleShape)
        d.esHoy -> Modifier.border(2.dp, tinta, CircleShape)
        else -> Modifier
    }
    Box(Modifier.size(42.dp).then(fondo), contentAlignment = Alignment.Center) { NumeroDia(d, if (d.conPeso && !elegido) Color.White else tinta, fuerte = d.conPeso || elegido) }
}

@Composable
private fun Datos(u: CalendarioUi, alPeso: (String?, LocalDate) -> Unit, alDetalle: (String) -> Unit) {
    val nombre = nombreMes(u.mes).substringBeforeLast(' ').lowercase()
    val p = u.elegido.peso.takeIf { u.elegidoALaVista }
    if (p != null) ConPeso(u.elegido.titulo, p, { alPeso(p.id, u.elegido.fecha) }) { alDetalle(p.id) }
    else if (u.elegidoALaVista) SinPeso(u.elegido.titulo, u.elegido.fecha == u.hoy) { alPeso(null, u.elegido.fecha) }
    if (u.delMes.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(if (LocalPreferenciasUi.current.compacto) Espacio.xs else Espacio.s)) {
        Text(if (p != null) "Más en $nombre" else "Pesos de $nombre", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = Espacio.s, top = Espacio.xs).semantics { heading() })
        u.delMes.forEach { f -> FichaPeso(f, { alDetalle(f.id) }) }
    } else if (!u.elegidoALaVista) Text("Sin pesos en $nombre.", style = MaterialTheme.typography.bodyLarge, color = LocalColoresKiloTrazo.current.textoSuave, modifier = Modifier.padding(Espacio.s))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConPeso(titulo: String, p: PesoDia, alCorregir: () -> Unit, alDetalle: () -> Unit) {
    val suave = LocalColoresKiloTrazo.current.textoSuave
    Tarjeta(Modifier.clip(MaterialTheme.shapes.medium).clickable(onClickLabel = "Ver el detalle", onClick = alDetalle)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = suave, modifier = Modifier.weight(1f).semantics { heading(); liveRegion = LiveRegionMode.Polite })
            Pildora(Iconos.Lapiz, "Corregir", principal = false, alPulsar = alCorregir)
        }
        // Si no caben juntos, uno debajo del otro.
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val (valor, unidad) = p.valor.split(" ").let { it.first() to it.getOrElse(1) { "" } }
            Row(Modifier.clearAndSetSemantics { contentDescription = p.valor }.padding(end = Espacio.l), verticalAlignment = Alignment.Bottom) {
                NumeroGrande(valor, LETRA_PESO, Modifier.weight(1f, fill = false))
                Text(" $unidad", style = MaterialTheme.typography.titleLarge, color = suave, modifier = Modifier.padding(bottom = 10.dp))
            }
            if (p.diferencia != null && p.anterior != null) Column(Modifier.align(Alignment.Bottom).padding(bottom = 10.dp).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.End) {
                Text(p.diferencia, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("desde el ${p.anterior}", style = MaterialTheme.typography.bodyMedium, color = suave)
            }
        }
        val datos = listOfNotNull(p.imc?.let { "IMC" to it }, p.hora?.let { "Hora" to it }, p.notas.takeIf { it.isNotBlank() }?.let { "Nota" to it })
        if (datos.isEmpty()) return@Tarjeta
        HorizontalDivider(color = LocalColoresKiloTrazo.current.borde)
        if (LocalDensity.current.fontScale > 1.3f) datos.forEach { (n, v) -> Dato(n, v, Modifier.fillMaxWidth()) }
        else Row(Modifier.padding(top = Espacio.xs), horizontalArrangement = Arrangement.spacedBy(Espacio.l)) { datos.forEach { (n, v) -> Dato(n, v, if (n == "Nota") Modifier.weight(2f) else Modifier.weight(1f)) } }
    }
}

@Composable
private fun Dato(nombre: String, valor: String, modifier: Modifier) = Column(modifier.semantics(mergeDescendants = true) {}) {
    Text(nombre, style = MaterialTheme.typography.bodyMedium, color = LocalColoresKiloTrazo.current.textoSuave)
    Text(valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SinPeso(titulo: String, esHoy: Boolean, alApuntar: () -> Unit) = Tarjeta {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
        Column(Modifier.align(Alignment.CenterVertically).padding(end = Espacio.s)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite })
            Text(if (esHoy) "Hoy, sin peso todavía" else "Sin peso este día", style = MaterialTheme.typography.bodyMedium, color = LocalColoresKiloTrazo.current.textoSuave)
        }
        Pildora(Iconos.Mas, "Apuntar", principal = true, alPulsar = alApuntar)
    }
}

/** Un botón pequeño con su icono. */
@Composable
private fun Pildora(icono: ImageVector, texto: String, principal: Boolean, alPulsar: () -> Unit) {
    val color = if (principal) LocalColoresKiloTrazo.current.sobreTrazo else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.clip(CircleShape).then(if (principal) Modifier.background(degradado()) else Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)).clickable(role = Role.Button, onClick = alPulsar).heightIn(min = 48.dp).padding(horizontal = Espacio.l),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.s),
    ) {
        Icon(icono, null, Modifier.size(18.dp), tint = color)
        Text(texto, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
    }
}

/** Los doce meses, con el último peso de cada uno. */
@Composable
private fun Anio(anio: Int, u: CalendarioUi, alMes: (YearMonth) -> Unit) {
    val d = LocalDensity.current
    val suave = LocalColoresKiloTrazo.current.textoSuave
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(1.2f))) {
        Month.entries.chunked(3).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(Espacio.m)) {
                fila.forEach { x ->
                    val m = YearMonth.of(anio, x)
                    val p = u.porMes[m]
                    val si = m == u.mes
                    val futuro = m > YearMonth.from(u.hoy)
                    val nombre = nombreMes(m)
                    val tinta = if (si) LocalColoresKiloTrazo.current.sobreTrazo else MaterialTheme.colorScheme.onSurface
                    val floja = if (si) tinta else suave
                    Column(
                        Modifier.weight(1f).clip(MaterialTheme.shapes.medium).then(if (si) Modifier.background(degradado()) else Modifier.background(MaterialTheme.colorScheme.surfaceContainer))
                            .clickable(enabled = !futuro, role = Role.Button) { alMes(m) }.alpha(if (futuro) 0.5f else 1f).padding(horizontal = 14.dp, vertical = Espacio.m)
                            .clearAndSetSemantics { contentDescription = nombre + when { futuro -> ": aún no ha llegado"; p == null -> ": sin pesos"; else -> ": ${p.valor} ${u.unidad}, ${pesos(p.cuantos)}" } },
                    ) {
                        Text(nombre.substringBeforeLast(' '), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = floja, maxLines = 1, softWrap = false)
                        Text(p?.valor ?: "–", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = tinta, maxLines = 1, softWrap = false, modifier = Modifier.padding(top = Espacio.xs))
                        Text(p?.let { pesos(it.cuantos) }.orEmpty(), style = MaterialTheme.typography.bodySmall, color = floja)
                    }
                }
            }
        }
    }
    Text("El último peso de cada mes, en ${u.unidad}. Toca uno para ver sus días.", style = MaterialTheme.typography.bodyMedium, color = suave, modifier = Modifier.padding(horizontal = Espacio.s))
}

private fun pesos(n: Int) = if (n == 1) "1 peso" else "$n pesos"
