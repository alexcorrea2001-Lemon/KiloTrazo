package io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.BuildConfig
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Dialogo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.ImagenLogo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo

private const val GITHUB = "https://github.com/alexcorrea2001-Lemon/KiloTrazo"

@Composable
fun AcercaScreen(vm: AjustesViewModel, act: ActualizarViewModel, alVolver: () -> Unit) {
    val a by vm.ajustes.collectAsStateWithLifecycle()
    val e by act.estado.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val c = LocalColoresKiloTrazo.current
    var leyendo by rememberSaveable { mutableStateOf<String?>(null) }
    PantallaAjustes("Acerca de", alVolver) {
        Column(Modifier.fillMaxWidth().padding(vertical = Espacio.s), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Espacio.s)) {
            ImagenLogo(a.icono, Modifier.size(88.dp))
            Text("KiloTrazo", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Versión ${BuildConfig.VERSION_NAME}", color = c.textoSuave)
        }
        Tarjeta {
            Text("Actualizaciones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            when (val s = e) {
                EstadoPantallaActualizar.Inicial -> Text(a.versionDisponible?.let { "Hay una versión nueva: $it" } ?: "Pulsa para comprobar si hay una versión nueva.", color = c.textoSuave)
                EstadoPantallaActualizar.Comprobando -> LinearProgressIndicator(Modifier.fillMaxWidth())
                EstadoPantallaActualizar.AlDia -> Text("Tienes la última versión.")
                is EstadoPantallaActualizar.Error -> Text(s.mensaje, color = c.aviso)
                is EstadoPantallaActualizar.Disponible -> {
                    Text("KiloTrazo ${s.etiqueta} disponible", fontWeight = FontWeight.SemiBold)
                    if (s.notas.isNotBlank()) Text(s.notas.take(1200), style = MaterialTheme.typography.bodySmall, color = c.textoSuave)
                }
                is EstadoPantallaActualizar.Descargando -> {
                    Text("Descargando… ${(s.progreso * 100).toInt()} %")
                    LinearProgressIndicator(progress = { s.progreso }, modifier = Modifier.fillMaxWidth())
                }
                EstadoPantallaActualizar.NecesitaPermiso -> Text("Para instalar, permite a KiloTrazo instalar apps. Solo hay que hacerlo una vez.", color = c.aviso)
                EstadoPantallaActualizar.Instalando -> Text("Instalando… La app se cerrará al terminar.")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
                when (e) {
                    is EstadoPantallaActualizar.Disponible -> Button(onClick = { act.actualizar() }) { Text("Actualizar") }
                    EstadoPantallaActualizar.NecesitaPermiso -> {
                        Button(onClick = { act.actualizar() }) { Text("Continuar") }
                        OutlinedButton(onClick = act::abrirPermiso) { Text("Dar permiso") }
                    }
                    EstadoPantallaActualizar.Comprobando, is EstadoPantallaActualizar.Descargando, EstadoPantallaActualizar.Instalando -> Unit
                    else -> OutlinedButton(onClick = { act.comprobar() }) { Text("Buscar actualizaciones") }
                }
            }
        }
        Tarjeta(relleno = false) {
            OpcionInterruptor(Iconos.Actualizar, "Comprobar cada día", "En segundo plano, sin gastar batería", a.buscarActualizaciones) { vm.buscarActualizaciones(it) }
            Linea()
            OpcionInterruptor(Iconos.Wifi, "Descargar solo con Wi-Fi", "Para no gastar datos móviles", a.actualizacionesSoloWifi) { vm.soloWifi(it) }
        }
        Tarjeta(relleno = false) {
            OpcionAjuste(Iconos.Escudo, "Privacidad", "Sin servidores, sin anuncios, sin rastreo") { leyendo = PRIVACIDAD }
            Linea()
            OpcionAjuste(Iconos.Codigo, "Licencia", "Código abierto con licencia MIT") { leyendo = LICENCIA }
            Linea()
            OpcionAjuste(Iconos.Info, "Novedades de cada versión", "Se abre en GitHub") { abrirEnlace(ctx, "$GITHUB/releases") }
            Linea()
            OpcionAjuste(Iconos.Nota, "Contar un problema o una idea", "Se abre en GitHub") { abrirEnlace(ctx, "$GITHUB/issues") }
        }
    }
    leyendo?.let { cual ->
        Dialogo(
            onDismissRequest = { leyendo = null },
            title = { Text(cual) },
            text = { Text(if (cual == PRIVACIDAD) TEXTO_PRIVACIDAD else TEXTO_LICENCIA, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = { leyendo = null }) { Text("Cerrar") } },
        )
    }
}

private fun abrirEnlace(ctx: Context, url: String) {
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private const val PRIVACIDAD = "Privacidad"
private const val LICENCIA = "Licencia"

private const val TEXTO_PRIVACIDAD = """KiloTrazo guarda solo lo que tú escribes: tu peso, tu altura, tus notas y los ajustes.

• Tus datos están en tu móvil, en una base de datos cifrada.
• No hay servidores propios: tus datos nunca pasan por el desarrollador.
• Sin anuncios, sin analítica, sin rastreo y sin ubicación.
• Las copias automáticas de Android están desactivadas para los datos de la app.
• Internet solo se usa para buscar y descargar versiones nuevas desde GitHub. No se envía ningún dato tuyo.

Para borrar todo lo que hay en el móvil, desinstala la app. Las copias que hayas guardado fuera siguen donde las pusiste."""

private const val TEXTO_LICENCIA = """KiloTrazo es software libre con licencia MIT. Incluye código de Sycee, con la misma licencia.

La letra es Barlow, Copyright 2017 The Barlow Project Authors, con licencia SIL Open Font License 1.1 (openfontlicense.org).

Copyright (c) 2026 alexcorrea2001-Lemon

Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE."""
