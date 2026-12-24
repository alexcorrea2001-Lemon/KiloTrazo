package io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes

import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alexcorrea2001lemon.kilotrazo.BuildConfig
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Iconos
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Tarjeta
import io.github.alexcorrea2001lemon.kilotrazo.ui.nav.Rutas
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.LocalColoresKiloTrazo

@Composable
fun AjustesScreen(vm: AjustesViewModel, alVolver: () -> Unit, ir: (String) -> Unit) = PantallaAjustes("Ajustes", alVolver) {
    val a by vm.ajustes.collectAsStateWithLifecycle()
    Tarjeta(relleno = false) {
        OpcionAjuste(Iconos.Paleta, "Apariencia", "Tema, color, icono y texto") { ir(Rutas.APARIENCIA) }
        Linea()
        OpcionAjuste(Iconos.Medida, "Medidas y unidades", "Qué mides y si usas kg o lb, cm o in") { ir(Rutas.TIPOS) }
    }
    Tarjeta(relleno = false) {
        OpcionAjuste(Iconos.Descargar, "Copias de seguridad", "Guarda y recupera todos tus datos") { ir(Rutas.DATOS) }
        Linea()
        OpcionAjuste(Iconos.Papelera, "Papelera", "Recupera lo que hayas borrado") { ir(Rutas.PAPELERA) }
        Linea()
        OpcionAjuste(Iconos.Escudo, "Seguridad", "Bloqueo, valores ocultos y capturas") { ir(Rutas.SEGURIDAD) }
    }
    Tarjeta(relleno = false) {
        OpcionAjuste(Iconos.Info, "Acerca de KiloTrazo", a.versionDisponible?.let { "Hay una versión nueva: $it" } ?: "Versión ${BuildConfig.VERSION_NAME}") { ir(Rutas.ACERCA) }
    }
}

@Composable
internal fun Linea() = HorizontalDivider(color = LocalColoresKiloTrazo.current.borde)
