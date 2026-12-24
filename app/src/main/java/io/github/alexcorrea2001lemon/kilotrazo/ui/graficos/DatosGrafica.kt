package io.github.alexcorrea2001lemon.kilotrazo.ui.graficos

import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Punto
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Tramo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.agrupar
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.fechaCorta
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoRango
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Formato
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

private const val DIAS_HUECO = 14

data class DatosGrafica(
    val tramos: List<Tramo>, val rango: ClosedRange<LocalDate>, val por: Agrupacion, val tipoId: String, val formato: Formato, val hoy: LocalDate,
) {
    fun valor(t: Tramo): String = if (por == Agrupacion.DIA) formato.valor(tipoId, t.valor) else formato.media(tipoId, t.valor)

    /** «78,4 kg · 15 mar 2030» o «Media 78,9 kg · Del 4 al 10 de marzo». */
    fun texto(t: Tramo): String = if (por == Agrupacion.DIA) "${valor(t)} · ${fechaCorta(t.desde)}" else "Media ${valor(t)} · ${textoRango(t.desde, t.hasta, hoy)}"
}

/** Lo del [rango], sin pasar de hoy. Una semana partida por el borde solo dice los días que de verdad cuentan. */
fun datosGrafica(puntos: List<Punto>, rango: ClosedRange<LocalDate>, por: Agrupacion, tipoId: String, formato: Formato, hoy: LocalDate): DatosGrafica {
    val r = rango.start..maxOf(rango.start, minOf(rango.endInclusive, hoy))
    val tramos = agrupar(puntos.filter { it.fecha in r }, por).map { it.copy(desde = maxOf(it.desde, r.start), hasta = minOf(it.hasta, r.endInclusive)) }
    return DatosGrafica(tramos, r, por, tipoId, formato, hoy)
}

/** De 0 a 1 según la fecha (no según el orden): los días sin registros también ocupan su sitio. */
fun posicionX(t: Tramo, r: ClosedRange<LocalDate>): Float {
    val total = ChronoUnit.DAYS.between(r.start, r.endInclusive)
    if (total == 0L) return 0.5f
    return (ChronoUnit.DAYS.between(r.start, t.desde) + ChronoUnit.DAYS.between(r.start, t.hasta)) / 2f / total
}

/** Más de catorce días seguidos sin nada: la línea va discontinua, porque ahí no se sabe qué pasó. */
fun hayHueco(a: Tramo, b: Tramo): Boolean = ChronoUnit.DAYS.between(a.hasta, b.desde) > DIAS_HUECO

/** Posición en la lista del punto más cercano a [x] (de 0 a 1). */
fun tramoCercano(x: Float, d: DatosGrafica): Int? = d.tramos.indices.minByOrNull { abs(posicionX(d.tramos[it], d.rango) - x) }

/** Lo que lee TalkBack. */
fun descripcion(d: DatosGrafica): String {
    val t = d.tramos
    if (t.isEmpty()) return "Gráfica sin registros."
    val que = when (d.por) {
        Agrupacion.DIA -> if (t.size == 1) "1 registro" else "${t.size} registros"
        Agrupacion.SEMANA -> if (t.size == 1) "1 media semanal" else "${t.size} medias semanales"
        Agrupacion.MES -> if (t.size == 1) "1 media mensual" else "${t.size} medias mensuales"
        Agrupacion.ANIO -> if (t.size == 1) "1 media anual" else "${t.size} medias anuales"
    }
    val inicio = "Gráfica con $que, del ${fechaCorta(d.rango.start)} al ${fechaCorta(d.rango.endInclusive)}."
    if (d.formato.oculto) return "$inicio Valores ocultos."
    return "$inicio Primero ${d.valor(t.first())}, último ${d.valor(t.last())}, mínimo ${d.valor(t.minBy { it.valor })}, máximo ${d.valor(t.maxBy { it.valor })}."
}
