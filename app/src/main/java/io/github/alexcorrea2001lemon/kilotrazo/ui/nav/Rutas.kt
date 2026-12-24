package io.github.alexcorrea2001lemon.kilotrazo.ui.nav

import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.aTexto
import java.time.LocalDate

object Rutas {
    const val INICIO = "inicio"
    const val HISTORIAL = "historial"
    const val CALENDARIO = "calendario"
    const val ESTADISTICAS = "estadisticas?periodo={periodo}"
    const val PESO = "peso?id={id}&fecha={fecha}"
    const val MEDIDAS = "medidas?id={id}&fecha={fecha}"
    const val DETALLE = "detalle/{id}"
    const val AJUSTES = "ajustes"
    const val APARIENCIA = "ajustes/apariencia"
    const val SEGURIDAD = "ajustes/seguridad"
    const val TIPOS = "ajustes/medidas"
    const val DATOS = "ajustes/copias"
    const val PAPELERA = "ajustes/papelera"
    const val ACERCA = "ajustes/acerca"

    fun peso(id: String? = null, fecha: LocalDate? = null) = "peso?id=${id.orEmpty()}&fecha=${fecha?.toString().orEmpty()}"
    /** Con [id] se corrige una sola medida. */
    fun medidas(id: String? = null, fecha: LocalDate? = null) = "medidas?id=${id.orEmpty()}&fecha=${fecha?.toString().orEmpty()}"
    fun detalle(id: String) = "detalle/$id"

    /** Sin [periodo], el que estuviera puesto (o el mes de hoy). */
    fun estadisticas(periodo: Periodo? = null) = "estadisticas" + if (periodo != null) "?periodo=${periodo.aTexto()}" else ""

    val PRINCIPALES = listOf(INICIO, HISTORIAL, CALENDARIO, ESTADISTICAS)
}
