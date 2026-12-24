package io.github.alexcorrea2001lemon.kilotrazo.ui.comun

import androidx.compose.runtime.compositionLocalOf
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.Ajustes
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.TIPO_IMC
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearAltura
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearDiferenciaImc
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearDiferenciaLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearDiferenciaPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearImc
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.formatearPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.textoPorcentaje
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.TIPO_PESO

/** Si los valores están ocultos (modo discreto). Lo pone MainActivity para toda la app. */
val LocalDiscreto = compositionLocalOf { false }

/** Convierte los valores guardados en texto con las unidades elegidas, o en «•• kg» si están ocultos. */
data class Formato(val unidadPeso: UnidadPeso = UnidadPeso.KG, val unidadLongitud: UnidadLongitud = UnidadLongitud.CM, val oculto: Boolean = false) {
    fun peso(gramos: Int): String = if (oculto) "•• ${unidadPeso.simbolo}" else formatearPeso(gramos, unidadPeso)
    fun longitud(decimasMm: Int): String = if (oculto) "•• ${unidadLongitud.simbolo}" else formatearLongitud(decimasMm, unidadLongitud)
    fun imc(milesimas: Int): String = if (oculto) "••" else formatearImc(milesimas)
    fun altura(decimasMm: Int): String = if (oculto) "••" else formatearAltura(decimasMm, unidadLongitud)
    fun valor(tipoId: String, v: Int): String = when (tipoId) { TIPO_PESO -> peso(v); TIPO_IMC -> imc(v); else -> longitud(v) }
    fun diferencia(tipoId: String, v: Int): String = when {
        oculto -> "••"
        tipoId == TIPO_PESO -> formatearDiferenciaPeso(v, unidadPeso)
        tipoId == TIPO_IMC -> formatearDiferenciaImc(v)
        else -> formatearDiferenciaLongitud(v, unidadLongitud)
    }
    /** Las medias y sus diferencias, con un solo decimal. */
    fun media(tipoId: String, v: Int): String = when {
        oculto || tipoId == TIPO_IMC -> valor(tipoId, v)
        tipoId == TIPO_PESO -> formatearPeso(v, unidadPeso, unDecimal = true)
        else -> formatearLongitud(v, unidadLongitud, unDecimal = true)
    }
    fun diferenciaMedia(tipoId: String, v: Int): String = when {
        oculto -> "••"
        tipoId == TIPO_PESO -> formatearDiferenciaPeso(v, unidadPeso, unDecimal = true)
        tipoId == TIPO_IMC -> formatearDiferenciaImc(v)
        else -> formatearDiferenciaLongitud(v, unidadLongitud, unDecimal = true)
    }
    fun porcentaje(porMil: Int): String = if (oculto) "••" else textoPorcentaje(porMil)
}

fun Ajustes.formato() = Formato(unidadPeso, unidadLongitud, modoDiscreto)
