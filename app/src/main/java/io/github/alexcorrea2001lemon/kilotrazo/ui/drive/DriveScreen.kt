package io.github.alexcorrea2001lemon.kilotrazo.ui.drive

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.EstadoDrive
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.Recibido
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonPrincipal
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Dialogo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.LocalDiscreto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.PantallaTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo

@Composable
fun DriveScreen(vm: DriveViewModel, alVolver: () -> Unit, alConflictos: () -> Unit) {
    val u by vm.ui.collectAsStateWithLifecycle()
    val ventana by vm.ventana.collectAsStateWithLifecycle()
    val google = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { vm.respuestaDeGoogle(it.data) }
    LaunchedEffect(ventana) { ventana?.let { vm.ventanaAbierta(); google.launch(IntentSenderRequest.Builder(it).build()) } }
    DriveContenido(u, vm, alVolver, alConflictos)
}

@Composable
private fun DriveContenido(u: DriveUi, vm: DriveViewModel, alVolver: () -> Unit, alConflictos: () -> Unit) {
    val ctx = LocalContext.current
    var dejando by rememberSaveable { mutableStateOf(false) }
    PantallaTrazo(
        PaddingValues(),
        cabecera = {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = Espacio.xs), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = alVolver) { Icon(Iconos.Atras, "Atrás") }
                Text("Google Drive", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = Espacio.s).then(if (u.e.conectado) Modifier.semantics { heading() } else Modifier))
            }
            Column(Modifier.padding(start = Espacio.xxl, end = Espacio.xxl, top = Espacio.s, bottom = Espacio.xxl + Espacio.s)) {
                when {
                    u.cargando -> Unit
                    u.e.conectado -> CabeceraConectado(u, { vm.conectar(elegirCarpeta = true) }) { abrir(ctx, "https://docs.google.com/spreadsheets/d/${u.e.hoja}") }
                    else -> CabeceraSinConectar()
                }
            }
        },
        hoja = {
            if (u.ocupado) LinearProgressIndicator(Modifier.fillMaxWidth())
            // El error de fondo ya se enseña aparte: no se repite.
            u.mensaje?.takeIf { it != u.e.error || !u.e.conectado }?.let {
                Text(it, color = if (u.esError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            when {
                u.cargando -> Unit
                u.e.conectado -> Conectado(u, vm, alConflictos) { dejando = true }
                else -> SinConectar(u.ocupado, { vm.conectar(elegirCarpeta = it) }, { vm.conectar(elegirCarpeta = false, recuperar = true) }, alVolver)
            }
        },
    )
    if (dejando) Dialogo(
        onDismissRequest = { dejando = false },
        title = { Text("¿Dejar de usar Drive?") },
        text = { Text("Tus datos siguen en este móvil, y la hoja y las copias siguen en tu Drive. Dejarán de actualizarse. Puedes volver a conectar cuando quieras.") },
        confirmButton = { Button(onClick = { dejando = false; vm.desconectar() }) { Text("Dejar de usar") } },
        dismissButton = { TextButton(onClick = { dejando = false }) { Text("Cancelar") } },
    )
    u.copias?.let { Copias(it, vm) }
}

@Composable
private fun CabeceraSinConectar() {
    Text("¿Dónde guardamos tus datos?", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
    Text("En tu Google Drive, en la carpeta que tú digas. Podrás cambiarla cuando quieras.", style = MaterialTheme.typography.bodyLarge, color = LocalColoresKiloTrazo.current.cabeceraSuave, modifier = Modifier.padding(top = Espacio.m))
}

@Composable
private fun ColumnScope.SinConectar(ocupado: Boolean, alConectar: (Boolean) -> Unit, alRecuperar: () -> Unit, alVolver: () -> Unit) {
    Opcion("Elegir una carpeta mía", "Se abrirá tu Drive para que toques la que quieras.", !ocupado) { alConectar(true) }
    Raya()
    Opcion("Crear una carpeta nueva", "Se llamará KiloTrazo y estará en Mi unidad.", !ocupado) { alConectar(false) }
    Raya()
    Opcion("Ya usaba KiloTrazo", "Busca tus datos en tu Drive y los recupera en este móvil.", !ocupado, alRecuperar)
    Raya()
    Suave("La app solo podrá ver lo que ella misma guarde, no el resto de tu Drive. Podrás corregir tus pesos en la hoja, también desde un ordenador.")
    TextButton(onClick = alVolver, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Seguir sin Drive") }
}

@Composable
private fun Opcion(titulo: String, texto: String, activa: Boolean, alPulsar: () -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(enabled = activa, role = Role.Button, onClick = alPulsar).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.l),
) {
    Column(Modifier.weight(1f)) { Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold); Suave(texto) }
    Icon(Iconos.ChevronDer, null, tint = LocalColoresKiloTrazo.current.textoSuave)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CabeceraConectado(u: DriveUi, alCambiar: () -> Unit, alVer: () -> Unit) {
    val c = LocalColoresKiloTrazo.current
    Text("Se guarda en", style = MaterialTheme.typography.bodyLarge, color = c.cabeceraSuave)
    Text(u.e.carpeta ?: "Una carpeta de tu Drive", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = Espacio.xs, bottom = Espacio.xl))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.m), verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
        val alto = Modifier.heightIn(min = 48.dp)
        Button(alCambiar, alto, enabled = !u.ocupado, colors = ButtonDefaults.buttonColors(containerColor = c.accion, contentColor = c.sobreTrazo)) { Text("Cambiar carpeta") }
        if (u.e.hoja != null) Button(alVer, alto, colors = ButtonDefaults.buttonColors(containerColor = c.cabeceraAlta, contentColor = c.sobreCabecera)) { Text("Ver en Drive") }
    }
}

@Composable
private fun ColumnScope.Conectado(u: DriveUi, vm: DriveViewModel, alConflictos: () -> Unit, alDejar: () -> Unit) {
    val e = u.e
    Decisiones(e, u.ocupado, vm, alConflictos)
    Dato("Hoja con tus pesos", textoHoja(e, vm::cuando))
    e.recibido?.let { Suave("Lo último que llegó de la hoja: ${textoRecibido(it)} (${vm.cuando(it.cuando).minuscula()}).") }
    if (e.avisos.isNotEmpty()) Tarjeta(fondo = LocalColoresKiloTrazo.current.avisoFondo) {
        Text(if (e.avisos.size == 1) "Una fila de la hoja no se ha tenido en cuenta" else "${e.avisos.size} filas de la hoja no se han tenido en cuenta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        // Con los valores ocultos, tampoco se enseña lo que pone en la celda.
        val oculto = LocalDiscreto.current
        e.avisos.take(MAX_AVISOS).forEach { Text(if (oculto) it.sinCitas() else it) }
        if (e.avisos.size > MAX_AVISOS) Text("Y ${e.avisos.size - MAX_AVISOS} más.")
    }
    Raya()
    Dato("Copia de cada día", e.ultimaCopia?.let { "Última copia: ${vm.cuando(it).minuscula()}. Con ella recuperas todo en un móvil nuevo." } ?: "Se guardará la primera cuando apuntes un peso.")
    if (e.ultimaCopia != null) TextButton(vm::verCopias, enabled = !u.ocupado) { Text("Volver a una copia anterior") }
    Raya()
    Dato("Tu cuenta", e.cuenta.orEmpty())
    Row(Modifier.fillMaxWidth().toggleable(e.soloWifi, role = Role.Switch, onValueChange = vm::soloWifi).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Guardar solo con wifi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Switch(e.soloWifi, onCheckedChange = null)
    }
    BotonPrincipal(if (u.ocupado) "Guardando…" else "Guardar ahora", activo = !u.ocupado, alPulsar = vm::guardarAhora)
    TextButton(onClick = alDejar, enabled = !u.ocupado, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Dejar de usar Drive") }
}

/** Lo que solo puede decidir la persona, siempre arriba. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Decisiones(e: EstadoDrive, ocupado: Boolean, vm: DriveViewModel, alConflictos: () -> Unit) {
    when {
        e.reconectar -> Aviso("Google pide que vuelvas a dar permiso", "Mientras tanto, tus pesos se siguen guardando en este móvil.") { Button({ vm.conectar(elegirCarpeta = false) }, enabled = !ocupado) { Text("Volver a conectar") } }
        e.error != null -> Aviso("No se ha podido guardar en Drive", e.error) {}
    }
    e.nota?.let { Aviso("Sobre la carpeta", it) { TextButton(vm::notaLeida) { Text("Entendido") } } }
    if (e.faltan > 0) Aviso("En la hoja faltan ${e.faltan} pesos", "No se ha borrado nada en el móvil. ¿Los has quitado a propósito?") {
        Button(vm::reponerLosQueFaltan, enabled = !ocupado) { Text("Volver a ponerlos") }
        OutlinedButton(vm::borrarLosQueFaltan, enabled = !ocupado) { Text("Borrarlos también aquí") }
    }
    if (e.conflictos > 0) Aviso(
        if (e.conflictos == 1) "Un peso no coincide" else "${e.conflictos} pesos no coinciden", if (e.conflictos == 1) "Ha cambiado en el móvil y en la hoja. No se toca nada hasta que elijas." else "Han cambiado en el móvil y en la hoja. No se toca ninguno hasta que elijas.",
    ) { Button(alConflictos) { Text(if (e.conflictos == 1) "Elegir cuál vale" else "Elegir cuáles valen") } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Aviso(titulo: String, texto: String, botones: @Composable () -> Unit) = Tarjeta(fondo = LocalColoresKiloTrazo.current.avisoFondo) {
    Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Text(texto)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.s)) { botones() }
}

@Composable
private fun Dato(titulo: String, texto: String) = Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
    Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    Suave(texto)
}

@Composable
private fun Suave(texto: String) = Text(texto, style = MaterialTheme.typography.bodyLarge, color = LocalColoresKiloTrazo.current.textoSuave)

@Composable
private fun Raya() = HorizontalDivider(color = LocalColoresKiloTrazo.current.borde)

@Composable
private fun Copias(copias: List<CopiaDrive>, vm: DriveViewModel) {
    var elegida by rememberSaveable { mutableStateOf<String?>(null) }
    val c = copias.firstOrNull { it.id == elegida }
    Dialogo(
        onDismissRequest = vm::cerrarCopias,
        title = { Text(if (c == null) "Volver a una copia" else "¿Volver a esta copia?") },
        text = {
            if (c != null) Text("${c.cuando}. El móvil y la hoja quedarán como estaban entonces. Antes se guarda una copia de lo que hay ahora.")
            else if (copias.isEmpty()) Text("Aún no hay copias en tu Drive.")
            else Column { copias.forEach { x -> Text(x.cuando, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { elegida = x.id }.heightIn(min = 48.dp).padding(vertical = Espacio.m)) } }
        },
        confirmButton = { if (c != null) Button(onClick = { vm.volverA(c.id) }) { Text("Volver a esta") } },
        dismissButton = { TextButton(onClick = { if (c != null) elegida = null else vm.cerrarCopias() }) { Text(if (c != null) "Atrás" else "Cancelar") } },
    )
}

private const val MAX_AVISOS = 5

private val CITA = Regex(" «[^»]*»")
internal fun String.sinCitas() = replace(CITA, "")

/** Sin ninguna app que abra enlaces no pasa nada. */
private fun abrir(ctx: Context, enlace: String) { try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(enlace))) } catch (e: ActivityNotFoundException) { Unit } }

private fun String.minuscula() = replaceFirstChar(Char::lowercase)

private fun textoHoja(e: EstadoDrive, cuando: (Long) -> String): String {
    val hora = e.ultima?.let { cuando(it).minuscula() } ?: return "Aún no se ha guardado."
    return if (e.pendiente || e.error != null) "Última vez: $hora. Hay cambios que se guardarán en cuanto se pueda." else "Al día. Última vez: $hora. Si la corriges allí, también cambia aquí."
}

internal fun textoRecibido(r: Recibido): String = listOfNotNull(
    r.nuevos.takeIf { it > 0 }?.let { if (it == 1) "1 peso nuevo" else "$it pesos nuevos" },
    r.corregidos.takeIf { it > 0 }?.let { if (it == 1) "1 corregido" else "$it corregidos" },
    r.borrados.takeIf { it > 0 }?.let { if (it == 1) "1 borrado, que está en la papelera" else "$it borrados, que están en la papelera" },
).joinToString(", ")
