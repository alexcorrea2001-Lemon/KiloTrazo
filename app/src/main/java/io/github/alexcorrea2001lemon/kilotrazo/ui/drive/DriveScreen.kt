package io.github.alexcorrea2001lemon.kilotrazo.ui.drive

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.Nube
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.Recibido
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.Linea
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.NotaAjuste
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.OpcionAjuste
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.OpcionInterruptor
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.PantallaAjustes
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.BotonPrincipal
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Dialogo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.LocalDiscreto
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.degradado
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo
import kotlinx.coroutines.launch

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
    var dejando by rememberSaveable { mutableStateOf(false) }
    PantallaAjustes("Google Drive", alVolver) {
        if (u.ocupado) LinearProgressIndicator(Modifier.fillMaxWidth())
        // El error de fondo ya se enseña aparte: no se repite.
        u.mensaje?.takeIf { it != u.e.error || !u.e.conectado }?.let {
            Text(it, color = if (u.esError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        when {
            u.cargando -> Unit
            u.e.conectado -> Conectado(u, vm, alConflictos) { dejando = true }
            else -> SinConectar(u.ocupado, { vm.conectar(elegirCarpeta = false) }, { vm.conectar(elegirCarpeta = false, recuperar = true) }, alVolver)
        }
    }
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
private fun ColumnScope.SinConectar(ocupado: Boolean, alCrear: () -> Unit, alRecuperar: () -> Unit, alVolver: () -> Unit) {
    Text("Guarda tus pesos en tu Drive", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = Espacio.s).semantics { heading() })
    Tarjeta(relleno = false) {
        OpcionAjuste(Iconos.Carpeta, "Empezar a guardar", "Se creará la carpeta «KiloTrazo» en tu Drive. Después puedes moverla a donde quieras.") { if (!ocupado) alCrear() }
        Linea()
        OpcionAjuste(Iconos.Descargar, "Ya usaba KiloTrazo", "Busca tus datos en tu Drive y los recupera en este móvil.") { if (!ocupado) alRecuperar() }
    }
    NotaAjuste("La app solo podrá ver lo que ella misma guarde, no el resto de tu Drive. Podrás corregir tus pesos en la hoja, también desde un ordenador.")
    TextButton(onClick = alVolver, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Seguir sin Drive") }
}

/** De un vistazo: si está todo guardado y desde cuándo. */
@Composable
private fun Estado(e: EstadoDrive, cuando: (Long) -> String) {
    val alDia = e.alDia
    val c = LocalColoresKiloTrazo.current
    val forma = MaterialTheme.shapes.medium
    CompositionLocalProvider(LocalContentColor provides if (alDia) c.sobreTrazo else MaterialTheme.colorScheme.onSurface) {
        Row(
            Modifier.fillMaxWidth().then(if (alDia) Modifier.background(degradado(), forma) else Modifier.background(MaterialTheme.colorScheme.surfaceContainer, forma)).padding(Espacio.l).semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Espacio.l),
        ) {
            Icon(if (alDia) Iconos.Check else Iconos.Nube, null, Modifier.size(32.dp))
            Column(Modifier.weight(1f)) {
                Text(if (alDia) "Al día" else if (e.ultima == null) "Aún no se ha guardado" else "Hay cambios por guardar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(e.ultima?.let { "Última vez: ${cuando(it).minuscula()}" } ?: "Se guardará en cuanto se pueda", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun ColumnScope.Conectado(u: DriveUi, vm: DriveViewModel, alConflictos: () -> Unit, alDejar: () -> Unit) {
    val e = u.e
    val ctx = LocalContext.current
    var moviendo by rememberSaveable { mutableStateOf(false) }
    Decisiones(e, u.ocupado, vm, alConflictos)
    Estado(e, vm::cuando)
    if (e.avisos.isNotEmpty()) Tarjeta(fondo = LocalColoresKiloTrazo.current.avisoFondo) {
        Text(if (e.avisos.size == 1) "Una fila de la hoja no se ha tenido en cuenta" else "${e.avisos.size} filas de la hoja no se han tenido en cuenta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        // Con los valores ocultos, tampoco se enseña lo que pone en la celda.
        val oculto = LocalDiscreto.current
        e.avisos.take(MAX_AVISOS).forEach { Text(if (oculto) it.sinCitas() else it) }
        if (e.avisos.size > MAX_AVISOS) Text("Y ${e.avisos.size - MAX_AVISOS} más.")
    }
    Tarjeta(relleno = false) {
        OpcionAjuste(Iconos.Carpeta, e.carpeta ?: "Una carpeta de tu Drive", "La carpeta donde se guarda. Toca para cambiarla de sitio") { moviendo = true }
        Linea()
        OpcionAjuste(Iconos.Historial, "Hoja con tus pesos", e.recibido?.let { "Lo último que llegó de ella: ${textoRecibido(it)} (${vm.cuando(it.cuando).minuscula()})" } ?: "Si la corriges, cambia también aquí", alPulsar = e.hoja?.let { id -> { abrir(ctx, "https://docs.google.com/spreadsheets/d/$id") } })
        Linea()
        OpcionAjuste(Iconos.Descargar, "Copia de cada día", e.ultimaCopia?.let { "Última copia: ${vm.cuando(it).minuscula()}. Toca para volver a una anterior" } ?: "Se guardará la primera cuando apuntes un peso", alPulsar = e.ultimaCopia?.let { { if (!u.ocupado) vm.verCopias() } })
    }
    Tarjeta(relleno = false) { OpcionInterruptor(Iconos.Wifi, "Guardar solo con wifi", if (e.soloWifi) "Sin wifi, espera" else "Ahora usa también los datos", e.soloWifi, vm::soloWifi) }
    NotaAjuste("Tu cuenta: ${e.cuenta.orEmpty()}")
    BotonPrincipal(if (u.ocupado) "Guardando…" else "Guardar ahora", activo = !u.ocupado, alPulsar = vm::guardarAhora)
    TextButton(onClick = alDejar, enabled = !u.ocupado, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Dejar de usar Drive") }
    if (moviendo) MoverCarpeta(e, { moviendo = false }, { moviendo = false; vm.conectar(elegirCarpeta = true) }) { moviendo = false; abrir(ctx, "https://drive.google.com/drive/folders/${e.carpetaId}") }
}

/** La carpeta se mueve desde Drive: la app la reconoce por su identificador, esté donde esté. */
@Composable
private fun MoverCarpeta(e: EstadoDrive, alCerrar: () -> Unit, alElegir: () -> Unit, alAbrir: () -> Unit) = Dialogo(
    onDismissRequest = alCerrar,
    title = { Text("Cambiar la carpeta de sitio") },
    text = {
        Column(verticalArrangement = Arrangement.spacedBy(Espacio.m)) {
            Text("Muévela desde Drive, como cualquier otra. KiloTrazo la seguirá encontrando.")
            listOf("Abre la carpeta en Drive.", "Toca los tres puntos y «Mover».", "Elige dónde la quieres.").forEachIndexed { i, t -> Text("${i + 1}. $t", color = MaterialTheme.colorScheme.onSurface) }
            TextButton(onClick = alElegir) { Text("Usar otra carpeta mía") }
        }
    },
    confirmButton = { Button(onClick = alAbrir, enabled = e.carpetaId != null) { Text("Abrir en Drive") } },
    dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
)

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

internal fun textoRecibido(r: Recibido): String = listOfNotNull(
    r.nuevos.takeIf { it > 0 }?.let { if (it == 1) "1 peso nuevo" else "$it pesos nuevos" },
    r.corregidos.takeIf { it > 0 }?.let { if (it == 1) "1 corregido" else "$it corregidos" },
    r.borrados.takeIf { it > 0 }?.let { if (it == 1) "1 borrado, que está en la papelera" else "$it borrados, que están en la papelera" },
).joinToString(", ")
