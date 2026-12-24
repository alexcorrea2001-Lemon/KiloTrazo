package io.github.alexcorrea2001lemon.kilotrazo.ui.historial

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaCorta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BarraCabecera
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonOjo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EstadoVacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.FilasEsqueleto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.RADIO_HOJA
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.RangoFechas
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.TituloCabecera
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalPreferenciasUi
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistorialScreen(vm: HistorialViewModel, relleno: PaddingValues, alPeso: () -> Unit, alDetalle: (String) -> Unit, alBorrar: (String, Deshacer) -> Unit) {
    val u by vm.ui.collectAsStateWithLifecycle()
    val filtro by vm.filtro.collectAsStateWithLifecycle()
    val alcance = rememberCoroutineScope()
    var eligiendoFechas by rememberSaveable { mutableStateOf(false) }
    val c = LocalColoresKiloTrazo.current
    Column(Modifier.fillMaxSize().background(c.hoja).padding(bottom = relleno.calculateBottomPadding())) {
        CompositionLocalProvider(LocalContentColor provides c.sobreCabecera) {
            Column(Modifier.background(c.cabecera).statusBarsPadding().padding(bottom = Espacio.m)) {
                BarraCabecera({ TituloCabecera("Historial") }) {
                    BotonOjo()
                    IconButton(onClick = { vm.filtrar { it.copy(ascendente = !it.ascendente) } }) {
                        Icon(Iconos.Ordenar, if (filtro.ascendente) "Orden: primero lo más antiguo" else "Orden: primero lo más reciente")
                    }
                    IconButton(onClick = alPeso) { Icon(Iconos.Mas, "Apuntar peso") }
                }
            }
        }
        Box(Modifier.background(c.cabecera)) { Box(Modifier.fillMaxWidth().height(RADIO_HOJA).background(c.hoja, RoundedCornerShape(topStart = RADIO_HOJA, topEnd = RADIO_HOJA))) }
        // En pantallas anchas, la cabecera va de lado a lado y la lista, centrada.
        Column(Modifier.widthIn(max = 760.dp).align(Alignment.CenterHorizontally).weight(1f)) {
            if (!u.sinRegistros) {
                Row(Modifier.fillMaxWidth().padding(horizontal = Espacio.l), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
                    OutlinedTextField(
                        filtro.texto, { t -> vm.filtrar { it.copy(texto = t) } }, singleLine = true, placeholder = { Text("Buscar en notas y fechas") }, shape = CircleShape,
                        leadingIcon = { Icon(Iconos.Buscar, null) },
                        trailingIcon = if (filtro.texto.isNotEmpty()) { { IconButton(onClick = { vm.filtrar { it.copy(texto = "") } }) { Icon(Iconos.Cerrar, "Borrar la búsqueda") } } } else null,
                        modifier = Modifier.weight(1f),
                    )
                    FilledTonalIconButton(onClick = { eligiendoFechas = true }, modifier = Modifier.size(52.dp)) { Icon(Iconos.Calendario, "Elegir fechas") }
                }
                if (filtro.activo) Row(Modifier.padding(horizontal = Espacio.l), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (filtro.desde != null) textoFechas(filtro.desde, filtro.hasta) else "", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(start = Espacio.s))
                    TextButton(onClick = vm::limpiar) { Text("Quitar filtros") }
                }
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = Espacio.xxl + if (relleno.calculateBottomPadding() == 0.dp) WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else 0.dp)) {
                when {
                    u.cargando -> item { FilasEsqueleto(modifier = Modifier.padding(Espacio.l)) }
                    u.sinRegistros -> item { EstadoVacio(Iconos.Historial, "Aquí verás tu historial", "Cada peso que apuntes aparecerá en esta lista.", accion = "Apuntar peso", alPulsar = alPeso) }
                    u.meses.isEmpty() -> item { EstadoVacio(Iconos.Buscar, "Nada con esos filtros", "Prueba con otras fechas o con otro texto.", accion = "Quitar filtros", alPulsar = vm::limpiar) }
                }
                u.meses.forEach { mes ->
                    stickyHeader(key = mes.nombre) {
                        Text(
                            mes.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = LocalColoresKiloTrazo.current.textoSuave,
                            modifier = Modifier.fillMaxWidth().background(LocalColoresKiloTrazo.current.hoja).padding(horizontal = Espacio.xl, vertical = Espacio.s).semantics { heading() },
                        )
                    }
                    items(mes.filas, key = { it.id }) { f ->
                        val borrar: () -> Unit = { alcance.launch { alBorrar("${f.nombre} en la papelera", vm.borrar(f)) } }
                        Box(Modifier.animateItem()) { FilaBorrable(f, alPulsar = { alDetalle(f.id) }, alBorrar = borrar) }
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

private fun textoFechas(a: LocalDate?, b: LocalDate?): String = when {
    a == null -> ""
    b == null || a == b -> fechaCorta(a)
    else -> "${fechaCorta(a)} – ${fechaCorta(b)}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilaBorrable(f: FilaUi, alPulsar: () -> Unit, alBorrar: () -> Unit) {
    // No se guarda entre pantallas: si al deshacer volviera el estado «deslizado», la fila se borraría otra vez.
    val densidad = LocalDensity.current
    val umbral = SwipeToDismissBoxDefaults.positionalThreshold
    val estado = remember(f.id) { SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, densidad, positionalThreshold = umbral) }
    LaunchedEffect(estado.currentValue) {
        if (estado.currentValue == SwipeToDismissBoxValue.EndToStart) { alBorrar(); estado.reset() } // si se deshace, la fila vuelve a su sitio
    }
    SwipeToDismissBox(
        estado, enableDismissFromStartToEnd = false,
        backgroundContent = {
            Row(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(horizontal = Espacio.xl),
                horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically,
            ) { Icon(Iconos.Papelera, null, Modifier.size(24.dp)) }
        },
    ) {
        val compacto = LocalPreferenciasUi.current.compacto
        Row(
            Modifier.fillMaxWidth().background(LocalColoresKiloTrazo.current.hoja).clickable(onClick = alPulsar)
                .heightIn(min = if (compacto) 48.dp else 64.dp).padding(horizontal = Espacio.xl, vertical = if (compacto) Espacio.xs else Espacio.s)
                .semantics(mergeDescendants = true) { customActions = listOf(CustomAccessibilityAction("Borrar") { alBorrar(); true }) },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.m),
        ) {
            Column(Modifier.weight(1f)) {
                Text(f.fecha, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                if (f.notas.isNotBlank()) Text(
                    f.notas, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall, color = LocalColoresKiloTrazo.current.textoSuave,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(f.valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (f.diferencia != null) Text(f.diferencia, style = MaterialTheme.typography.bodySmall, color = LocalColoresKiloTrazo.current.textoSuave)
            }
        }
    }
}
