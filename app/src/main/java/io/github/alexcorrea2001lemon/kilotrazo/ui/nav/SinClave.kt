package io.github.alexcorrea2001lemon.kilotrazo.ui.nav

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Dialogo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio

/** [alEmpezarDeCero] devuelve false si no se ha podido. Android ha perdido la clave con la que se cifran los datos (o no responde): se explica en vez de cerrar la app. */
@Composable
fun SinClave(alReintentar: () -> Unit, alEmpezarDeCero: () -> Boolean) {
    var confirmando by rememberSaveable { mutableStateOf(false) }
    var haFallado by rememberSaveable { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(Espacio.xxl).widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(Espacio.l, androidx.compose.ui.Alignment.CenterVertically),
        ) {
            Text("No se pueden abrir tus datos", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
            Text("Tus registros están cifrados con una clave que guarda Android, y ahora mismo no la devuelve. A veces se arregla reiniciando el móvil.")
            Text("Si sigue igual, puedes empezar de cero y restaurar una copia de seguridad.")
            if (haFallado) Text("No se ha podido empezar de cero. Reinicia el móvil y vuelve a intentarlo.", color = MaterialTheme.colorScheme.error)
            Button(onClick = alReintentar, modifier = Modifier.fillMaxWidth()) { Text("Reintentar") }
            OutlinedButton(onClick = { confirmando = true }, modifier = Modifier.fillMaxWidth()) { Text("Empezar de cero") }
        }
    }
    if (confirmando) Dialogo(
        onDismissRequest = { confirmando = false },
        title = { Text("¿Empezar de cero?") },
        text = { Text("La app se abrirá vacía. Los datos que no se pueden abrir se apartan sin borrarlos, pero solo recuperarás tus registros si tienes una copia de seguridad.") },
        confirmButton = { Button(onClick = { confirmando = false; haFallado = !alEmpezarDeCero() }) { Text("Empezar de cero") } },
        dismissButton = { TextButton(onClick = { confirmando = false }) { Text("Cancelar") } },
    )
}
