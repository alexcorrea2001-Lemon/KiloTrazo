package io.github.alexcorrea2001lemon.kilotrazo.ui.inicio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.Ajustes
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.seisMeses
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonOjo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.DatoCorto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EncabezadoSeccion
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EstadoVacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.FilasEsqueleto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.NumeroGrande
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.PantallaTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.FichaPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.FilaUi
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalPreferenciasUi

@Composable
fun InicioScreen(
    vm: InicioViewModel, relleno: PaddingValues, alAjustes: () -> Unit, alPeso: () -> Unit, alAltura: () -> Unit, alDetalle: (String) -> Unit, alCopias: () -> Unit, alDrive: () -> Unit, alPeriodo: (Periodo) -> Unit, alHistorial: () -> Unit,
) {
    val u by vm.ui.collectAsStateWithLifecycle()
    LifecycleStartEffect(vm) { vm.alVolver(); onStopOrDispose {} }
    val verCambio = { alPeriodo(seisMeses(u.hoy).let { Periodo.Fechas(it.start, it.endInclusive) }) }
    PantallaTrazo(
        relleno,
        arriba = {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = Espacio.xxl, end = Espacio.m), verticalAlignment = Alignment.CenterVertically) {
                Text(u.fecha, style = MaterialTheme.typography.bodyLarge, color = LocalColoresKiloTrazo.current.textoSuave, modifier = Modifier.weight(1f))
                BotonOjo()
                IconButton(onClick = alAjustes) { Icon(Iconos.Ajustes, "Ajustes") }
            }
            if (u.ultimo != null) UltimoPeso(u) { u.ultimoId?.let(alDetalle) }
        },
        abajo = {
            when {
                u.cargando -> FilasEsqueleto(3)
                u.ultimo == null -> EstadoVacio(Iconos.Peso, "Apunta tu primer peso", "Solo tardas unos segundos. Tus datos se quedan en este móvil.", accion = "Apuntar peso", alPulsar = alPeso)
                else -> { Datos(u, alAltura, verCambio); Anteriores(u.anteriores, alDetalle, alHistorial) }
            }
            u.avisoDrive?.let { AvisoInicio("Google Drive", it, "Ver qué pasa", alDrive) }
            if (u.avisoCopia) AvisoInicio("Guarda una copia", "Hace un mes o más que no guardas una copia. Si pierdes el móvil sin ella, perderías tus registros.", "Guardar una copia", alCopias)
        },
    )
}

private const val LETRA_PESO = 128

/** El último peso, en grande. Mismo color al subir y al bajar: la app no opina. */
@Composable
private fun UltimoPeso(u: InicioUi, alDetalle: () -> Unit) {
    val (valor, unidad) = u.ultimo.orEmpty().split(" ").let { it.first() to it.getOrElse(1) { "" } }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = Espacio.m).clip(MaterialTheme.shapes.large).clickable(onClickLabel = "Ver el detalle", onClick = alDetalle).padding(start = Espacio.m, end = Espacio.m, top = Espacio.l, bottom = Espacio.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.clearAndSetSemantics { contentDescription = "Último peso: ${u.ultimo}"; heading() }, verticalAlignment = Alignment.Bottom) {
            NumeroGrande(valor, LETRA_PESO, Modifier.weight(1f, fill = false), alineado = Alignment.Center)
            Text(" $unidad", style = MaterialTheme.typography.headlineMedium, color = LocalColoresKiloTrazo.current.textoSuave, modifier = Modifier.padding(bottom = Espacio.xl))
        }
        u.variacion?.let { Text(it, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
    }
}

@Composable
private fun AvisoInicio(titulo: String, texto: String, boton: String, alPulsar: () -> Unit) = Tarjeta(fondo = LocalColoresKiloTrazo.current.avisoFondo) {
    Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Text(texto)
    TextButton(onClick = alPulsar) { Text(boton) }
}

/** Los pesos de antes, con las mismas fichas que el Historial. */
@Composable
private fun Anteriores(l: List<FilaUi>, alDetalle: (String) -> Unit, alHistorial: () -> Unit) {
    if (l.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(if (LocalPreferenciasUi.current.compacto) Espacio.xs else Espacio.s)) {
        EncabezadoSeccion("Últimos pesos", Modifier.padding(start = Espacio.s), accion = "Ver todos", alPulsar = alHistorial)
        l.forEach { f -> FichaPeso(f, { alDetalle(f.id) }) }
    }
}

/** El cambio, el IMC y la altura. Con el texto grande, uno debajo de otro. */
@Composable
private fun Datos(u: InicioUi, alAltura: () -> Unit, alCambio: () -> Unit) {
    val datos = listOfNotNull(
        u.cambio?.let { Triple(it.titulo, it.valor, Modifier.clickable(onClickLabel = "Ver las estadísticas", onClick = alCambio)) },
        u.imc?.let { Triple("IMC", it, Modifier) },
        u.altura?.let { Triple("Altura", it, Modifier.clickable(onClickLabel = "Cambiar la altura", onClick = alAltura)) },
    )
    if (datos.isNotEmpty()) Tarjeta(relleno = false) {
        if (LocalDensity.current.fontScale > 1.3f) Column(Modifier.padding(vertical = Espacio.s)) { datos.forEach { (n, v, m) -> DatoCorto(n, v, m.fillMaxWidth().padding(horizontal = Espacio.xl, vertical = Espacio.s)) } }
        else Row(Modifier.fillMaxWidth().padding(horizontal = Espacio.s), horizontalArrangement = if (datos.size > 1) Arrangement.SpaceBetween else Arrangement.Start) {
            datos.forEach { (n, v, m) -> DatoCorto(n, v, m.padding(horizontal = Espacio.m, vertical = Espacio.l)) }
        }
    }
    if (u.altura == null) TextButton(onClick = alAltura) { Text("Añade tu altura para ver tu IMC") }
}
