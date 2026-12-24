package io.github.alexcorrea2001lemon.kilotrazo.ui.historial

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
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
import io.github.alexcorrea2001lemon.kilotrazo.ui.bloqueo.LocalBloqueada
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Barra
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonOjo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EstadoVacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.FilasEsqueleto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalPreferenciasUi
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistorialScreen(vm: HistorialViewModel, relleno: PaddingValues, alPeso: () -> Unit, alDetalle: (String) -> Unit, alBorrar: (String, Deshacer) -> Unit) {
    val u by vm.ui.collectAsStateWithLifecycle()
    val filtro by vm.filtro.collectAsStateWithLifecycle()
    val alcance = rememberCoroutineScope()
    var eligiendoFechas by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(bottom = relleno.calculateBottomPadding())) {
        Barra("Historial") {
            BotonOjo()
            IconButton(onClick = { vm.filtrar { it.copy(ascendente = !it.ascendente) } }) {
                Icon(Iconos.Ordenar, if (filtro.ascendente) "Orden: primero lo más antiguo" else "Orden: primero lo más reciente")
            }
        }
        if (!u.sinRegistros) {
            OutlinedTextField(
                filtro.texto, { t -> vm.filtrar { it.copy(texto = t) } }, singleLine = true, placeholder = { Text("Buscar en notas y fechas") },
                leadingIcon = { Icon(Iconos.Buscar, null) },
                trailingIcon = if (filtro.texto.isNotEmpty()) { { IconButton(onClick = { vm.filtrar { it.copy(texto = "") } }) { Icon(Iconos.Cerrar, "Borrar la búsqueda") } } } else null,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Espacio.l),
            )
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Espacio.l, vertical = Espacio.xs), horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
                FilterChip(filtro.desde != null, { eligiendoFechas = true }, { Text(textoFechas(filtro.desde, filtro.hasta)) }, leadingIcon = { Icon(Iconos.Calendario, null) })
                if (u.tipos.size > 1) u.tipos.forEach { (id, nombre) -> FilterChip(id in filtro.tipos, { vm.alternarTipo(id) }, { Text(nombre) }) }
                if (filtro.activo) TextButton(onClick = vm::limpiar) { Text("Quitar filtros") }
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 96.dp)) {
            when {
                u.cargando -> item { FilasEsqueleto(modifier = Modifier.padding(Espacio.l)) }
                u.sinRegistros -> item { EstadoVacio(Iconos.Historial, "Aquí verás tu historial", "Cada peso y cada medida que apuntes aparecerá en esta lista.", accion = "Apuntar peso", alPulsar = alPeso) }
                u.meses.isEmpty() -> item { EstadoVacio(Iconos.Buscar, "Nada con esos filtros", "Prueba con otras fechas o con otro texto.", accion = "Quitar filtros", alPulsar = vm::limpiar) }
            }
            u.meses.forEach { mes ->
                stickyHeader(key = mes.nombre) {
                    Text(
                        mes.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = LocalColoresKiloTrazo.current.textoSuave,
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(horizontal = Espacio.xl, vertical = Espacio.s).semantics { heading() },
                    )
                }
                items(mes.filas, key = { it.id }) { f ->
                    val borrar: () -> Unit = { alcance.launch { alBorrar("${f.nombre} en la papelera", vm.borrar(f)) } }
                    Box(Modifier.animateItem()) { FilaBorrable(f, alPulsar = { alDetalle(f.id) }, alBorrar = borrar) }
                }
            }
        }
    }
    if (eligiendoFechas && !LocalBloqueada.current) RangoFechas(filtro.desde, filtro.hasta, alCerrar = { eligiendoFechas = false }) { a, b ->
        vm.filtrar { it.copy(desde = a, hasta = b) }
        eligiendoFechas = false
    }
}

private fun textoFechas(a: LocalDate?, b: LocalDate?): String = when {
    a == null -> "Fechas"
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
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).clickable(onClick = alPulsar)
                .heightIn(min = if (compacto) 48.dp else 64.dp).padding(horizontal = Espacio.xl, vertical = if (compacto) Espacio.xs else Espacio.s)
                .semantics(mergeDescendants = true) { customActions = listOf(CustomAccessibilityAction("Borrar") { alBorrar(); true }) },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.m),
        ) {
            Icon(if (f.esPeso) Iconos.Peso else Iconos.Medida, null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(f.nombre, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                    listOf(f.fecha, f.notas).filter { it.isNotBlank() }.joinToString(" · "), maxLines = 1, overflow = TextOverflow.Ellipsis,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RangoFechas(desde: LocalDate?, hasta: LocalDate?, alCerrar: () -> Unit, alElegir: (LocalDate?, LocalDate?) -> Unit) {
    fun ms(f: LocalDate?) = f?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
    fun dia(ms: Long?) = ms?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
    val estado = rememberDateRangePickerState(ms(desde), ms(hasta))
    DatePickerDialog(
        onDismissRequest = alCerrar,
        confirmButton = {
            TextButton(enabled = estado.selectedStartDateMillis != null, onClick = {
                val a = dia(estado.selectedStartDateMillis)
                alElegir(a, dia(estado.selectedEndDateMillis) ?: a) // con una sola fecha, solo ese día
            }) { Text("Aplicar") }
        },
        dismissButton = { TextButton(onClick = { alElegir(null, null) }) { Text("Todas") } },
    ) {
        DateRangePicker(estado, Modifier.weight(1f), title = { Text("Elige las fechas", Modifier.padding(start = Espacio.xxl, top = Espacio.l)) })
    }
}
