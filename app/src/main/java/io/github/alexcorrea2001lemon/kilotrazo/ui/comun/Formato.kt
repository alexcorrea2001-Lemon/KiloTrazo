package io.github.alexcorrea2001lemon.kilotrazo.ui.comun

import androidx.compose.runtime.compositionLocalOf
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.Ajustes
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearDiferenciaLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearDiferenciaPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.TIPO_PESO

/** Si los valores están ocultos (modo discreto). Lo pone MainActivity para toda la app. */
val LocalDiscreto = compositionLocalOf { false }

/** Convierte los valores guardados en texto con las unidades elegidas, o en «•• kg» si están ocultos. */
data class Formato(val unidadPeso: UnidadPeso = UnidadPeso.KG, val unidadLongitud: UnidadLongitud = UnidadLongitud.CM, val oculto: Boolean = false) {
    fun peso(gramos: Int): String = if (oculto) "•• ${unidadPeso.simbolo}" else formatearPeso(gramos, unidadPeso)
    fun longitud(decimasMm: Int): String = if (oculto) "•• ${unidadLongitud.simbolo}" else formatearLongitud(decimasMm, unidadLongitud)
    fun valor(tipoId: String, v: Int): String = if (tipoId == TIPO_PESO) peso(v) else longitud(v)
    fun diferencia(tipoId: String, v: Int): String = when {
        oculto -> "••"
        tipoId == TIPO_PESO -> formatearDiferenciaPeso(v, unidadPeso)
        else -> formatearDiferenciaLongitud(v, unidadLongitud)
    }
}

fun Ajustes.formato() = Formato(unidadPeso, unidadLongitud, modoDiscreto)
