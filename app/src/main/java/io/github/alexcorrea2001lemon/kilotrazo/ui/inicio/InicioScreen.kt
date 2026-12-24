package io.github.alexcorrea2001lemon.kilotrazo.ui.inicio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.lunesDe
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Barra
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonOjo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EncabezadoSeccion
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EstadoVacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.FilasEsqueleto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.ValorAnimado
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.Grafica
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import java.time.YearMonth

/** Desde este ancho (tablet en horizontal), dos columnas. */
private const val ANCHO_DOS_COLUMNAS = 840

@Composable
fun InicioScreen(
    vm: InicioViewModel, relleno: PaddingValues, alAjustes: () -> Unit, alPeso: () -> Unit, alMedidas: () -> Unit,
    alHistorial: () -> Unit, alDetalle: (String) -> Unit, alCopias: () -> Unit, alPeriodo: (Periodo) -> Unit,
) {
    val u by vm.ui.collectAsStateWithLifecycle()
    LifecycleStartEffect(vm) { vm.alVolver(); onStopOrDispose {} }
    val dosColumnas = LocalConfiguration.current.screenWidthDp >= ANCHO_DOS_COLUMNAS
    val evolucion: @Composable ColumnScope.() -> Unit = {
        when {
            u.cargando -> FilasEsqueleto()
            u.ultimo == null -> Tarjeta {
                EstadoVacio(Iconos.Peso, "Apunta tu primer peso", "Solo tardas unos segundos. Tus datos se quedan en este móvil.", accion = u.textoBoton, alPulsar = alPeso)
            }
            else -> UltimoPeso(u, alPeso) { u.ultimoId?.let(alDetalle) }
        }
        if (u.avisoCopia) AvisoCopia(alCopias)
        Resumenes(u, alPeriodo)
        u.grafica?.let { g ->
            Tarjeta(relleno = false) {
                Column(
                    Modifier.fillMaxWidth().clickable(onClickLabel = "Ver las estadísticas") { alPeriodo(InicioViewModel.ultimosDias(u.hoy).let { Periodo.Fechas(it.start, it.endInclusive) }) }.padding(Espacio.l),
                    verticalArrangement = Arrangement.spacedBy(Espacio.m),
                ) {
                    Text("Últimos 30 días", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Grafica(g, alto = 160.dp, interactiva = false)
                }
            }
        }
    }
    val registros: @Composable ColumnScope.() -> Unit = {
        if (u.recientes.size > 1) {
            Column(verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
                EncabezadoSeccion("Últimas mediciones", accion = "Ver todas", alPulsar = alHistorial)
                Tarjeta(relleno = false) { u.recientes.forEach { r -> Fila(r.fecha, r.valor, r.diferencia) { alDetalle(r.id) } } }
            }
        }
        if (!u.cargando) {
            Column(verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
                EncabezadoSeccion("Medidas", accion = "Apuntar", alPulsar = alMedidas)
                Tarjeta(relleno = u.medidas.isEmpty()) {
                    if (u.medidas.isEmpty()) Text("Aún no has apuntado ninguna medida.", color = LocalColoresKiloTrazo.current.textoSuave)
                    u.medidas.forEach { m -> Fila(m.nombre, m.valor, m.fecha) { alDetalle(m.id) } }
                }
            }
        }
    }
    Column(Modifier.widthIn(max = if (dosColumnas) 1200.dp else 760.dp).fillMaxSize().padding(bottom = relleno.calculateBottomPadding())) {
        Barra("KiloTrazo") {
            BotonOjo()
            IconButton(onClick = alAjustes) { Icon(Iconos.Ajustes, "Ajustes") }
        }
        val cuerpo = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Espacio.l).padding(bottom = 88.dp)
        if (dosColumnas) {
            Row(cuerpo, horizontalArrangement = Arrangement.spacedBy(Espacio.xxl)) {
                Column(Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(Espacio.l), content = evolucion)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Espacio.l), content = registros)
            }
        } else {
            Column(cuerpo, verticalArrangement = Arrangement.spacedBy(Espacio.l)) { evolucion(); registros() }
        }
    }
}

@Composable
private fun AvisoCopia(alCopias: () -> Unit) = Tarjeta(fondo = LocalColoresKiloTrazo.current.avisoFondo) {
    Text("Guarda una copia", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Text("Hace un mes o más que no guardas una copia. Si pierdes el móvil sin ella, perderías tus registros.")
    TextButton(onClick = alCopias) { Text("Guardar una copia") }
}

/** Semana y mes, uno al lado del otro; con el texto grande, uno debajo del otro. */
@Composable
private fun Resumenes(u: InicioUi, alPeriodo: (Periodo) -> Unit) {
    val semana = u.semana ?: return
    val mes = u.mes ?: return
    val abrirSemana = { alPeriodo(Periodo.Semana(lunesDe(u.hoy))) }
    val abrirMes = { alPeriodo(Periodo.Mes(YearMonth.from(u.hoy))) }
    if (LocalDensity.current.fontScale > 1.3f) {
        Resumen(semana, "que la anterior", Modifier.fillMaxWidth(), abrirSemana)
        Resumen(mes, "que el anterior", Modifier.fillMaxWidth(), abrirMes)
    } else {
        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Espacio.m)) {
            Resumen(semana, "que la anterior", Modifier.weight(1f).fillMaxHeight(), abrirSemana)
            Resumen(mes, "que el anterior", Modifier.weight(1f).fillMaxHeight(), abrirMes)
        }
    }
}

@Composable
private fun Resumen(r: ResumenCorto, comparado: String, modifier: Modifier, alPulsar: () -> Unit) = Tarjeta(modifier, relleno = false) {
    val suave = LocalColoresKiloTrazo.current.textoSuave
    Column(Modifier.fillMaxSize().clickable(onClickLabel = "Ver las estadísticas", onClick = alPulsar).padding(Espacio.l)) {
        Text(r.titulo, style = MaterialTheme.typography.labelLarge, color = suave)
        Text(r.media, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        if (r.media != SIN_REGISTROS) Text("Media hasta hoy", style = MaterialTheme.typography.bodySmall, color = suave)
        if (r.diferencia != null) Text("${r.diferencia} $comparado", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun UltimoPeso(u: InicioUi, alPeso: () -> Unit, alDetalle: () -> Unit) = Tarjeta(fondo = LocalColoresKiloTrazo.current.heroe) {
    val suave = LocalColoresKiloTrazo.current.textoSuave
    Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Ver el detalle", onClick = alDetalle)) {
        Text("Último peso", style = MaterialTheme.typography.labelLarge, color = suave)
        ValorAnimado(u.gramos, u.formato::peso, MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold))
        Text(u.fecha, style = MaterialTheme.typography.bodyMedium, color = suave)
        // Mismo color al subir y al bajar: la app no opina.
        u.variacion?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
    }
    Button(onClick = alPeso, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(u.textoBoton) }
}

@Composable
private fun Fila(titulo: String, valor: String, detalle: String?, alPulsar: () -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(onClick = alPulsar).heightIn(min = 60.dp).padding(horizontal = Espacio.l, vertical = Espacio.s).semantics(mergeDescendants = true) {},
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(titulo, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    Column(horizontalAlignment = Alignment.End) {
        Text(valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (detalle != null) Text(detalle, style = MaterialTheme.typography.bodySmall, color = LocalColoresKiloTrazo.current.textoSuave)
    }
}
