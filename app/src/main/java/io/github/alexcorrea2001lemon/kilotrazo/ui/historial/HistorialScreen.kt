package io.github.alexcorrea2001lemon.kilotrazo.ui.historial

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.FiltroHistorial
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaCorta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BarraPrincipal
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonOjo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EstadoVacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.FilasEsqueleto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.RADIO_PANEL
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.RangoFechas
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.TituloPrincipal
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.fondoTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalPreferenciasUi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun HistorialScreen(vm: HistorialViewModel, relleno: PaddingValues, alPeso: () -> Unit, alDetalle: (String) -> Unit, alBorrar: (String, Deshacer) -> Unit) {
    val u by vm.ui.collectAsStateWithLifecycle()
    val filtro by vm.filtro.collectAsStateWithLifecycle()
    val alcance = rememberCoroutineScope()
    val lista = rememberLazyListState()
    var eligiendoFechas by rememberSaveable { mutableStateOf(false) }
    val conTitulos = filtro.activo
    // En qué posición de la lista empieza cada año. El primero no lleva título: ya se ve arriba cuál es.
    val inicios = remember(u.anios, conTitulos) { var n = 0; u.anios.mapIndexed { i, a -> (a.anio to n).also { n += a.filas.size + if (i > 0 || conTitulos) 1 else 0 } } }
    // Una lista se queda quieta en la fila que se está viendo. Pero lo que vuelve o se añade arriba del todo tiene que verse, y al cambiar el orden se empieza otra vez.
    val primera = u.anios.firstOrNull()?.filas?.firstOrNull()?.id
    val antes = remember { arrayOf<Any?>(primera, u.ascendente) }
    SideEffect {
        val arriba = lista.firstVisibleItemIndex == 0 && lista.firstVisibleItemScrollOffset == 0
        if (u.ascendente != antes[1] || (primera != antes[0] && arriba)) lista.requestScrollToItem(0)
        antes[0] = primera; antes[1] = u.ascendente
    }
    val visible by remember(inicios) { derivedStateOf { inicios.lastOrNull { it.second <= lista.firstVisibleItemIndex }?.first } }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(bottom = relleno.calculateBottomPadding())) {
        Bloque(u, filtro, vm, visible, alFechas = { eligiendoFechas = true }) { anio -> inicios.firstOrNull { it.first == anio }?.let { (_, n) -> alcance.launch { lista.animateScrollToItem(n) } } }
        // En pantallas anchas, el color va de lado a lado y la lista, centrada.
        LazyColumn(
            Modifier.widthIn(max = 760.dp).align(Alignment.CenterHorizontally).weight(1f).fillMaxWidth(), lista, verticalArrangement = Arrangement.spacedBy(if (LocalPreferenciasUi.current.compacto) Espacio.xs else Espacio.s),
            contentPadding = PaddingValues(start = Espacio.l, end = Espacio.l, top = Espacio.l, bottom = Espacio.xxl + if (relleno.calculateBottomPadding() == 0.dp) WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else 0.dp),
        ) {
            when {
                u.cargando -> item { FilasEsqueleto() }
                u.sinRegistros -> item { EstadoVacio(Iconos.Historial, "Aquí verás tu historial", "Cada peso que apuntes aparecerá en esta lista.", accion = "Apuntar peso", alPulsar = alPeso) }
                u.anios.isEmpty() -> item { EstadoVacio(Iconos.Buscar, "Nada con esos filtros", "Prueba con otras fechas o con otro texto.", accion = "Quitar filtros", alPulsar = vm::limpiar) }
            }
            u.anios.forEachIndexed { i, a ->
                if (i > 0 || conTitulos) item(key = a.anio) {
                    Text("${a.anio}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.animateItem().padding(start = Espacio.s, top = Espacio.m, bottom = Espacio.xs).semantics { heading() })
                }
                items(a.filas, key = { it.id }) { f ->
                    // Al borrar, la ficha se desvanece y las de abajo suben a ocupar su sitio; al deshacer, al revés.
                    Box(Modifier.animateItem(fadeInSpec = tween(320), placementSpec = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset.VisibilityThreshold), fadeOutSpec = tween(220))) {
                        FilaBorrable(f, alPulsar = { alDetalle(f.id) }) { alcance.launch { alBorrar("${f.nombre} en la papelera", vm.borrar(f)) } }
                    }
                }
            }
        }
    }
    if (eligiendoFechas) RangoFechas(filtro.desde, filtro.hasta, alCerrar = { eligiendoFechas = false }, alQuitar = { vm.filtrar { it.copy(desde = null, hasta = null) }; eligiendoFechas = false }) { a, b ->
        vm.filtrar { it.copy(desde = a, hasta = b) }
        eligiendoFechas = false
    }
}

/** Sobre el color del trazo, un poco de blanco: lo de encima se sigue leyendo, incluso mejor. */
internal const val ALFA_CLARA = 0.28f

/** El bloque de color: el título, el buscador detrás de la lupa y los años. */
@Composable
private fun Bloque(u: HistorialUi, filtro: FiltroHistorial, vm: HistorialViewModel, visible: Int?, alFechas: () -> Unit, alIr: (Int) -> Unit) {
    val tinta = LocalColoresKiloTrazo.current.sobreTrazo
    var buscando by rememberSaveable { mutableStateOf(filtro.activo) }
    CompositionLocalProvider(LocalContentColor provides tinta) {
        Column(Modifier.fillMaxWidth().fondoTrazo(RoundedCornerShape(bottomStart = RADIO_PANEL, bottomEnd = RADIO_PANEL)).statusBarsPadding().padding(bottom = Espacio.l)) {
            BarraPrincipal({ TituloPrincipal("Historial") }) {
                BotonOjo()
                if (!u.sinRegistros) {
                    IconButton(onClick = { if (buscando) vm.limpiar(); buscando = !buscando }) { Icon(if (buscando) Iconos.Cerrar else Iconos.Buscar, if (buscando) "Cerrar la búsqueda" else "Buscar") }
                    IconButton(onClick = { vm.filtrar { it.copy(ascendente = !it.ascendente) } }) { Icon(Iconos.Ordenar, if (filtro.ascendente) "Orden: primero lo más antiguo" else "Orden: primero lo más reciente") }
                }
            }
            AnimatedVisibility(buscando) { Buscador(filtro, vm, alFechas) }
            if (u.anios.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Espacio.xl), horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
                u.anios.forEach { (anio, _) ->
                    val si = anio == visible
                    Box(
                        Modifier.heightIn(min = 48.dp).clip(CircleShape).selectable(si, role = Role.Tab) { alIr(anio) }.semantics { contentDescription = "Ir a $anio" }, contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "$anio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = if (si) Color.White else tinta,
                            modifier = Modifier.background(if (si) tinta else Color.White.copy(alpha = ALFA_CLARA), CircleShape).padding(horizontal = Espacio.l, vertical = Espacio.s).clearAndSetSemantics {},
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Buscador(filtro: FiltroHistorial, vm: HistorialViewModel, alFechas: () -> Unit) = Column(Modifier.padding(horizontal = Espacio.xl).padding(bottom = Espacio.s)) {
    val tinta = LocalContentColor.current
    val claro = Color.White.copy(alpha = ALFA_CLARA)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
        TextField(
            filtro.texto, { t -> vm.filtrar { it.copy(texto = t) } }, singleLine = true, placeholder = { Text("Buscar en notas y fechas") }, shape = CircleShape, leadingIcon = { Icon(Iconos.Buscar, null) }, modifier = Modifier.weight(1f),
            colors = TextFieldDefaults.colors(
                focusedTextColor = tinta, unfocusedTextColor = tinta, cursorColor = tinta, focusedPlaceholderColor = tinta, unfocusedPlaceholderColor = tinta, focusedLeadingIconColor = tinta, unfocusedLeadingIconColor = tinta,
                focusedContainerColor = claro, unfocusedContainerColor = claro, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            ),
        )
        IconButton(onClick = alFechas, modifier = Modifier.size(56.dp).background(claro, CircleShape)) { Icon(Iconos.Filtro, "Elegir fechas") }
    }
    if (filtro.desde != null) Text(textoFechas(filtro.desde, filtro.hasta), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = Espacio.s, top = Espacio.s))
}

private fun textoFechas(a: LocalDate, b: LocalDate?): String = if (b == null || a == b) fechaCorta(a) else "${fechaCorta(a)} – ${fechaCorta(b)}"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilaBorrable(f: FilaUi, alPulsar: () -> Unit, alBorrar: () -> Unit) {
    // No se guarda entre pantallas: si al deshacer volviera el estado «deslizado», la fila se borraría otra vez.
    val densidad = LocalDensity.current
    val umbral = SwipeToDismissBoxDefaults.positionalThreshold
    val estado = remember(f.id) { SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, densidad, positionalThreshold = umbral) }
    LaunchedEffect(estado.currentValue) {
        if (estado.currentValue == SwipeToDismissBoxValue.EndToStart) {
            alBorrar()
            // La ficha ya se ha ido de la lista y esto no llega a pasar. Si sigue aquí es que no se ha podido borrar: vuelve a su sitio.
            delay(ESPERA_BORRADO)
            estado.reset()
        }
    }
    val forma = MaterialTheme.shapes.medium
    SwipeToDismissBox(
        estado, enableDismissFromStartToEnd = false,
        backgroundContent = {
            Row(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHighest, forma).padding(horizontal = Espacio.xl),
                horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically,
            ) { Icon(Iconos.Papelera, null, Modifier.size(24.dp)) }
        },
    ) {
        val compacto = LocalPreferenciasUi.current.compacto
        val grande = LocalDensity.current.fontScale > 1.3f
        val suave = LocalColoresKiloTrazo.current.textoSuave
        Row(
            Modifier.fillMaxWidth().clip(forma).background(MaterialTheme.colorScheme.surfaceContainer).clickable(onClick = alPulsar)
                .heightIn(min = if (compacto) 52.dp else 64.dp).padding(start = Espacio.s, end = Espacio.l, top = Espacio.xs, bottom = Espacio.xs)
                .semantics(mergeDescendants = true) { customActions = listOf(CustomAccessibilityAction("Borrar") { alBorrar(); true }) },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.m),
        ) {
            Column(
                Modifier.clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceContainerHighest).widthIn(min = 48.dp).heightIn(min = if (compacto) 42.dp else 48.dp).padding(horizontal = Espacio.xs),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text(f.dia, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(f.mes, style = MaterialTheme.typography.labelMedium, color = suave)
            }
            Column(Modifier.weight(1f)) {
                Text(f.cuando, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (f.notas.isNotBlank()) Text(f.notas, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = suave)
            }
            val cambio: @Composable () -> Unit = { if (f.diferencia != null) Text(f.diferencia, style = MaterialTheme.typography.bodyMedium, color = suave, maxLines = 1) }
            if (!grande) cambio()
            Column(horizontalAlignment = Alignment.End) {
                Text(f.valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                if (grande) cambio()
            }
        }
    }
}

private const val ESPERA_BORRADO = 2_000L
