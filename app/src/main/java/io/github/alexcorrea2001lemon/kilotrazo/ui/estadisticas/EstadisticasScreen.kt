package io.github.alexcorrea2001lemon.kilotrazo.ui.estadisticas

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Barra
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonOjo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EncabezadoSeccion
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EstadoVacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.FilasEsqueleto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.SelectorPeriodo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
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
    Column(Modifier.fillMaxSize().padding(bottom = relleno.calculateBottomPadding())) {
        Barra("Estadísticas") { BotonOjo() }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 88.dp), verticalArrangement = Arrangement.spacedBy(Espacio.l)) {
            when {
                u.cargando -> FilasEsqueleto(modifier = Modifier.padding(horizontal = Espacio.l))
                u.tipos.isEmpty() -> EstadoVacio(Iconos.Estadisticas, "Aquí verás tu evolución", "Cuando apuntes tu primer peso o tu primera medida, aparecerán sus gráficas y sus medias.", accion = "Apuntar peso", alPulsar = alPeso)
                else -> {
                    Column {
                        if (u.tipos.size > 1) FilaChips { u.tipos.forEach { (id, nombre) -> FilterChip(id == u.tipo, { vm.tipo(id) }, { Text(nombre) }) } }
                        FilaChips {
                            CLASES.forEach { (c, nombre) -> FilterChip(c == u.periodo.clase, { if (c == ClasePeriodo.FECHAS) eligiendo = Eligiendo.FECHAS else vm.clase(c) }, { Text(nombre) }) }
                        }
                        TituloPeriodo(u, vm::mover) { eligiendo = Eligiendo.PERIODO }
                    }
                    Column(Modifier.padding(horizontal = Espacio.l), verticalArrangement = Arrangement.spacedBy(Espacio.l)) {
                        TarjetaGrafica(u, vm::agrupar)
                        u.resumen?.let { TarjetaResumen(it) }
                        Comparacion(u, alElegir = { eligiendo = Eligiendo.COMPARAR }, alQuitar = { vm.compararCon(null) })
                        u.global?.let { TarjetaGlobal(it) }
                    }
                }
            }
        }
    }
    val cerrar = { eligiendo = Eligiendo.NADA }
    val clase = if (eligiendo == Eligiendo.FECHAS) ClasePeriodo.FECHAS else u.periodo.clase
    if (eligiendo != Eligiendo.NADA && u.tipos.isNotEmpty()) SelectorPeriodo(clase, u.comparado?.periodo.takeIf { eligiendo == Eligiendo.COMPARAR } ?: u.periodo, u.primero, u.hoy, cerrar) {
        if (eligiendo == Eligiendo.COMPARAR) vm.compararCon(it) else vm.periodo(it)
        cerrar()
    }
}

@Composable
private fun FilaChips(contenido: @Composable () -> Unit) =
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Espacio.l), horizontalArrangement = Arrangement.spacedBy(Espacio.s)) { contenido() }

@Composable
private fun TituloPeriodo(u: EstadisticasUi, alMover: (Int) -> Unit, alElegir: () -> Unit) {
    val nombre = when (u.periodo) { is Periodo.Semana -> "Semana"; is Periodo.Mes -> "Mes"; is Periodo.Anio -> "Año"; else -> "Periodo" }
    // «La semana anterior», «el mes anterior»: los dos sirven sin artículo.
    Row(Modifier.fillMaxWidth().padding(horizontal = Espacio.xs), verticalAlignment = Alignment.CenterVertically) {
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
private fun TarjetaGrafica(u: EstadisticasUi, alAgrupar: (Agrupacion) -> Unit) = Tarjeta {
    u.grafica?.let { Grafica(it) }
    if (u.agrupaciones.size > 1) {
        Text("Ver por", style = MaterialTheme.typography.labelLarge, color = LocalColoresKiloTrazo.current.textoSuave)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
            u.agrupaciones.forEach { a -> FilterChip(a == u.agrupacion, { alAgrupar(a) }, { Text(a.nombre()) }) }
        }
    }
}

@Composable
private fun TarjetaResumen(r: ResumenUi) = Tarjeta {
    Dato("Media", r.media, if (r.registros == 1) "1 registro" else "${r.registros} registros")
    Dato("Mínimo", r.minimo, r.minimoFecha)
    Dato("Máximo", r.maximo, r.maximoFecha)
    if (r.cambio != null) Dato("Cambio", r.cambio, "del primero al último")
}

@Composable
private fun Dato(nombre: String, valor: String, detalle: String?) = Row(
    Modifier.fillMaxWidth().heightIn(min = 40.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        Text(nombre, style = MaterialTheme.typography.bodyLarge)
        if (detalle != null) Text(detalle, style = MaterialTheme.typography.bodySmall, color = LocalColoresKiloTrazo.current.textoSuave)
    }
    Text(valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun Comparacion(u: EstadisticasUi, alElegir: () -> Unit, alQuitar: () -> Unit) {
    val c = u.comparado
    Column(verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
        EncabezadoSeccion("Comparación", accion = if (c == null) "Elegir fechas" else "Comparar con otro", alPulsar = alElegir)
        if (c == null) Text("Elige unas fechas para compararlas con todos tus registros.", style = MaterialTheme.typography.bodyMedium, color = LocalColoresKiloTrazo.current.textoSuave, modifier = Modifier.padding(horizontal = Espacio.xs))
        else Tarjeta {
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
private fun TarjetaGlobal(g: GlobalUi) = Column(verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
    EncabezadoSeccion("Desde el primer registro")
    Tarjeta {
        Dato("Diferencia", g.desdeInicio, "desde el ${g.primeraFecha}")
        Dato("En porcentaje", g.porcentaje, null)
        if (g.respectoAyer != null) Dato("Hoy respecto a ayer", g.respectoAyer, null)
    }
}
