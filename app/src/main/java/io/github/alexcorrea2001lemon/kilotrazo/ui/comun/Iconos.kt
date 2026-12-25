package io.github.alexcorrea2001lemon.kilotrazo.ui.comun

import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Iconos de trazo propios (24×24), los mismos de la maqueta. Pocos bytes y coherentes entre sí. */
object Iconos {
    internal fun trazo(nombre: String, vararg caminos: String, grosor: Float = 1.8f): ImageVector =
        ImageVector.Builder(nombre, 24.dp, 24.dp, 24f, 24f).apply {
            caminos.forEach {
                addPath(
                    pathData = addPathNodes(it),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = grosor,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    val Inicio by lazy { trazo("inicio", "M3 10.5 12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z") }
    val Historial by lazy { trazo("historial", "M4 6h16M4 12h16M4 18h10") }
    val Calendario by lazy { trazo("calendario", "M5 5h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM3 10h18M8 3v4M16 3v4") }
    val Estadisticas by lazy { trazo("estadisticas", "M3 17c4 0 4-8 8-8s4 4 10-4") }
    val Peso by lazy { trazo("peso", "M6 5h12a3 3 0 0 1 3 3v9a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V8a3 3 0 0 1 3-3zM8 10a5 5 0 0 1 8 0l-2 2.5h-4zM12 9.5v2") }
    val Medida by lazy { trazo("medida", "M3 9h18v7H3zM7 9v3M11 9v4M15 9v3M19 9v0") }
    val Hora by lazy { trazo("hora", "M12 3a9 9 0 1 1 0 18a9 9 0 1 1 0-18zM12 7v5l3 2") }
    val Ordenar by lazy { trazo("ordenar", "M7 4v16M7 20l-3-3M7 20l3-3M13 6h8M13 12h6M13 18h4") }
    val Buscar by lazy { trazo("buscar", "M11 4a7 7 0 1 1 0 14a7 7 0 1 1 0-14zM20 20l-3.5-3.5") }
    val Ajustes by lazy { trazo("ajustes", "M4 7h9M17 7h3M15 5a2 2 0 1 1 0 4a2 2 0 1 1 0-4zM4 17h3M11 17h9M9 15a2 2 0 1 1 0 4a2 2 0 1 1 0-4z") }
    val Ojo by lazy { trazo("ojo", "M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12zM12 9a3 3 0 1 1 0 6a3 3 0 1 1 0-6z") }
    val OjoTachado by lazy { trazo("ojo_tachado", "M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12zM4 4l16 16") }
    val Filtro by lazy { trazo("filtro", "M3 5h18l-7 8v6l-4 2v-8z") }
    val Nube by lazy { trazo("nube", "M7 18a4 4 0 0 1-.6-8A6 6 0 0 1 18 9a4.5 4.5 0 0 1-.5 9z") }
    val Carpeta by lazy { trazo("carpeta", "M3 7a2 2 0 0 1 2-2h4l2 3h8a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z") }
    val Comparar by lazy { trazo("comparar", "M8 20V4M4 8l4-4 4 4M16 4v16M12 16l4 4 4-4") }
    val FlechaAbajo by lazy { trazo("flecha_abajo", "M12 5v14M5 12l7 7 7-7", grosor = 2f) }
    val Arrastrar by lazy { trazo("arrastrar", "M5 9h14M5 15h14", grosor = 2f) }
    val Nota by lazy { trazo("nota", "M5 4h14v11l-5 5H5zM14 20v-5h5M8 9h8M8 13h5") }
    val Lapiz by lazy { trazo("lapiz", "M4 20h4L19 9l-4-4L4 16zM13.5 6.5l4 4") }
    val Papelera by lazy { trazo("papelera", "M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3") }
    val Mas by lazy { trazo("mas", "M12 5v14M5 12h14", grosor = 2.4f) }
    val Menos by lazy { trazo("menos", "M5 12h14", grosor = 2.4f) }
    val ChevronAbajo by lazy { trazo("chevron_abajo", "M6 9l6 6 6-6", grosor = 2.2f) }
    val Cerrar by lazy { trazo("cerrar", "M6 6l12 12M18 6 6 18", grosor = 2f) }
    val Atras by lazy { trazo("atras", "M19 12H5M11 18l-6-6 6-6", grosor = 2f) }
    val ChevronIzq by lazy { trazo("chevron_izq", "M15 6l-6 6 6 6", grosor = 2f) }
    val ChevronDer by lazy { trazo("chevron_der", "M9 6l6 6-6 6", grosor = 2f) }
    val Check by lazy { trazo("check", "M5 12l5 5L20 7", grosor = 2.2f) }
    val Descargar by lazy { trazo("descargar", "M12 4v12M6 10l6 6 6-6M4 20h16") }
    val Subir by lazy { trazo("subir", "M12 16V4M6 10l6-6 6 6M4 20h16") }
    val Info by lazy { trazo("info", "M12 3a9 9 0 1 1 0 18a9 9 0 1 1 0-18zM12 11v6M12 7.5v.5") }
    val Paleta by lazy { trazo("paleta", "M12 3a9 9 0 1 1 0 18a9 9 0 1 1 0-18zM12 3v18M12 8h5M12 12h7M12 16h5") }
    val Actualizar by lazy { trazo("actualizar", "M20 12a8 8 0 1 1-2.3-5.7M20 4v5h-5") }
    val Escudo by lazy { trazo("escudo", "M12 3l8 3v6c0 4.5-3.4 8.3-8 9-4.6-.7-8-4.5-8-9V6z") }
    val Wifi by lazy { trazo("wifi", "M2 9a15 15 0 0 1 20 0M5 12.5a10 10 0 0 1 14 0M8.5 16a5 5 0 0 1 7 0M12 19.5h.01", grosor = 2f) }
    val Aviso by lazy { trazo("aviso", "M12 3 2 20h20zM12 10v4M12 17h.01", grosor = 2f) }
    val Abrir by lazy { trazo("abrir", "M14 4h6v6M20 4l-9 9M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5") }
    val Codigo by lazy { trazo("codigo", "M8 8l-4 4 4 4M16 8l4 4-4 4M14 5l-4 14") }
}
