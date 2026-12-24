package io.github.alexcorrea2001lemon.kilotrazo.ui.nav

import java.time.LocalDate

object Rutas {
    const val INICIO = "inicio"
    const val HISTORIAL = "historial"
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

    val PRINCIPALES = listOf(INICIO, HISTORIAL)
}
