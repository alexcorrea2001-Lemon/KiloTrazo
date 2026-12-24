package io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.BloqueoTras
import io.github.alexcorrea2001lemon.kilotrazo.ui.bloqueo.Bloqueo
import io.github.alexcorrea2001lemon.kilotrazo.ui.bloqueo.Cerrojo
import io.github.alexcorrea2001lemon.kilotrazo.ui.bloqueo.actividad
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Espacio
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeguridadScreen(vm: AjustesViewModel, alVolver: () -> Unit) {
    val a by vm.ajustes.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val actividad = ctx.actividad()
    // Se mira al volver: la persona puede haber ido a los ajustes del móvil a poner un PIN.
    var disponible by remember { mutableStateOf(Bloqueo.disponible(ctx)) }
    LifecycleStartEffect(Unit) { disponible = Bloqueo.disponible(ctx); onStopOrDispose {} }
    var error by remember { mutableStateOf("") }
    PantallaAjustes("Seguridad", alVolver) {
        Tarjeta(relleno = false) {
            OpcionInterruptor(
                Iconos.Escudo, "Bloquear KiloTrazo",
                if (disponible || a.bloqueo) "Pide tu huella, tu cara o el PIN del móvil al abrir la app" else "Primero pon un PIN, un patrón o una huella en los ajustes del móvil",
                a.bloqueo,
            ) { v ->
                error = ""
                when {
                    !v -> vm.bloqueo(false)
                    disponible && actividad != null -> Bloqueo.pedir(actividad, "Activar el bloqueo", alConseguir = { Cerrojo.desbloquear(); vm.bloqueo(true) }, alFallar = { error = it })
                }
            }
            Linea()
            OpcionInterruptor(Iconos.OjoTachado, "Ocultar los valores", "Muestra •• en lugar de tus pesos y medidas", a.modoDiscreto) { v ->
                if (v) vm.discreto(true) else Bloqueo.siEresTu(ctx, "Mostrar los valores") { vm.discreto(false) }
            }
            Linea()
            OpcionInterruptor(Iconos.Ojo, "Ocultar en recientes y capturas", "La vista previa sale en blanco y no se pueden hacer capturas", a.ocultarEnRecientes) { vm.ocultarEnRecientes(it) }
        }
        if (error.isNotEmpty()) Text(error, color = LocalColoresKiloTrazo.current.aviso, style = MaterialTheme.typography.bodyMedium)
        if (a.bloqueo) {
            TituloAjustes("Volver a pedirlo tras")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.s)) {
                BloqueoTras.entries.forEach { t -> FilterChip(a.bloqueoTras == t, { vm.bloqueoTras(t) }, { Text(t.nombre) }) }
            }
        }
        NotaAjuste("KiloTrazo usa el bloqueo de tu propio móvil: no hay otra contraseña que recordar. Tus datos ya están cifrados aunque no actives nada de esto.")
    }
}
