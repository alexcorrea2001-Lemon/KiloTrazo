package io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaCorta
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoHora
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Dialogo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import java.time.Instant
import java.time.ZoneId

@Composable
fun DatosScreen(vm: DatosViewModel, alVolver: () -> Unit) {
    val e by vm.estado.collectAsStateWithLifecycle()
    val dias by vm.dias.collectAsStateWithLifecycle()
    var protegiendo by rememberSaveable { mutableStateOf(false) }
    // No se guarda si Android cierra la app: una contraseña no debe quedar escrita en ningún sitio.
    var clave by remember { mutableStateOf<String?>(null) }
    val guardar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri: Uri? ->
        if (uri != null) vm.guardar(uri, clave)
        clave = null
    }
    val abrir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? -> if (uri != null) vm.abrir(uri) }
    PantallaAjustes("Copias de seguridad", alVolver) {
        if (e.ocupado) LinearProgressIndicator(Modifier.fillMaxWidth())
        Tarjeta(relleno = false) {
            OpcionAjuste(Iconos.Descargar, "Guardar una copia", textoUltimaCopia(dias)) { clave = null; guardar.launch(vm.nombreArchivo()) }
            Linea()
            OpcionAjuste(Iconos.Escudo, "Guardar una copia con contraseña", "Nadie podrá abrirla sin ella") { protegiendo = true }
            Linea()
            OpcionAjuste(Iconos.Subir, "Restaurar una copia", "Sustituye todo lo que hay ahora en la app") { abrir.launch(arrayOf("*/*")) }
        }
        if (!e.pideContrasena) e.mensaje?.let {
            Text(
                it, color = if (e.esError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        NotaAjuste("La copia lleva todos tus registros, la papelera, tus medidas propias y el aspecto de la app. Guárdala fuera del móvil: si lo pierdes, es la forma de recuperarlo todo.")
        if (e.previas.isNotEmpty()) {
            TituloAjustes("Volver a como estaba")
            Tarjeta(relleno = false) {
                e.previas.forEachIndexed { i, p ->
                    if (i > 0) Linea()
                    OpcionAjuste(Iconos.Actualizar, "Antes de ${p.motivo}, el ${momento(p.fecha)}") { vm.abrirPrevia(p) }
                }
            }
        }
    }
    if (protegiendo) DialogoContrasena("Protege la copia", dosVeces = true, "Guardar", alCerrar = { protegiendo = false }) { c ->
        protegiendo = false
        clave = c
        guardar.launch(vm.nombreArchivo())
    }
    if (e.pideContrasena) DialogoContrasena("Escribe la contraseña de la copia", dosVeces = false, "Abrir", error = e.mensaje.takeIf { e.esError }, alCerrar = vm::cancelar) { vm.conContrasena(it) }
    e.porRestaurar?.let { c ->
        Dialogo(
            onDismissRequest = vm::cancelar,
            title = { Text("¿Restaurar esta copia?") },
            text = {
                Text(
                    "Es del ${momento(c.creada)} y tiene ${c.pesos.count { it.deletedAt == null }} pesos y ${c.medidas.count { it.deletedAt == null }} medidas. " +
                        "Sustituirá todo lo que hay ahora. Antes se guardará en este móvil una copia de lo actual, por si quieres volver atrás.",
                )
            },
            confirmButton = { Button(onClick = vm::confirmar, enabled = !e.ocupado) { Text("Restaurar") } },
            dismissButton = { TextButton(onClick = vm::cancelar) { Text("Cancelar") } },
        )
    }
}

private fun momento(ms: Long): String = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).let { "${fechaCorta(it.toLocalDate())} a las ${textoHora(it.toLocalTime())}" }

@Composable
private fun DialogoContrasena(titulo: String, dosVeces: Boolean, boton: String, error: String? = null, alCerrar: () -> Unit, alAceptar: (String) -> Unit) {
    var a by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    val distintas = dosVeces && b.isNotEmpty() && a != b
    Dialogo(
        onDismissRequest = alCerrar,
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Espacio.m)) {
                if (dosVeces) Text("Si la olvidas, nadie podrá abrir esta copia, tampoco tú. Apúntala en un lugar seguro.")
                Clave(a, "Contraseña", error) { a = it }
                if (dosVeces) Clave(b, "Repite la contraseña", if (distintas) "No coinciden" else null) { b = it }
            }
        },
        confirmButton = { Button(onClick = { alAceptar(a) }, enabled = a.isNotEmpty() && (!dosVeces || a == b)) { Text(boton) } },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } },
    )
}

@Composable
private fun Clave(valor: String, etiqueta: String, error: String? = null, alCambiar: (String) -> Unit) = OutlinedTextField(
    valor, alCambiar, singleLine = true, label = { Text(etiqueta) }, isError = error != null, supportingText = error?.let { { Text(it) } },
    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth(),
)
