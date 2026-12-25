package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo.Anio
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo.Fechas
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo.Mes
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo.Semana
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo.Todo
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.etiquetasEje
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.lasQueCaben
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoPeriodo
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class TextosPeriodoTest {
    private fun d(n: Int, mes: Int = 3, anio: Int = 2030) = LocalDate.of(anio, mes, n)
    private val hoy = d(15)

    @Test fun losQueNoHanTerminadoLoDicen() {
        assertEquals("Esta semana, hasta hoy", textoPeriodo(Semana(d(11)), hoy))
        assertEquals("Marzo 2030, hasta hoy", textoPeriodo(Mes(YearMonth.of(2030, 3)), hoy))
        assertEquals("2030, hasta hoy", textoPeriodo(Anio(2030), hoy))
    }

    @Test fun semanas() {
        assertEquals("Del 4 al 10 de marzo", textoPeriodo(Semana(d(4)), hoy))
        assertEquals("Del 25 de febrero al 3 de marzo", textoPeriodo(Semana(d(25, 2)), hoy))
        assertEquals("Del 31 dic 2029 al 6 ene 2030", textoPeriodo(Semana(d(31, 12, 2029)), hoy))
        assertEquals("Del 5 al 11 de marzo de 2029", textoPeriodo(Semana(d(5, 3, 2029)), hoy))
        assertEquals("Del 26 feb 2029 al 4 mar 2029", textoPeriodo(Semana(d(26, 2, 2029)), hoy))
    }

    @Test fun losDemas() {
        assertEquals("Febrero 2030", textoPeriodo(Mes(YearMonth.of(2030, 2)), hoy))
        assertEquals("2029", textoPeriodo(Anio(2029), hoy))
        assertEquals("Todo", textoPeriodo(Todo, hoy))
        assertEquals("Del 1 al 15 de marzo", textoPeriodo(Fechas(d(1), d(15)), hoy))
        assertEquals("15 mar 2030", textoPeriodo(Fechas(d(15), d(15)), hoy))
    }

    private fun textos(a: LocalDate, b: LocalDate) = etiquetasEje(a..b).map { it.second }

    @Test fun enPocosDiasSeEscribeElDia() {
        assertEquals(listOf(d(1) to "1 mar", d(8) to "8 mar", d(15) to "15 mar"), etiquetasEje(d(1)..d(15)))
        assertEquals("sin repetir", listOf(d(1) to "1 mar", d(2) to "2 mar"), etiquetasEje(d(1)..d(2)))
        assertEquals(listOf(d(1) to "1 mar"), etiquetasEje(d(1)..d(1)))
    }

    @Test fun enUnosMesesCadaMesEnSuPrimerDia() {
        assertEquals(listOf(d(4, 7) to "jul", d(1, 8) to "ago", d(1, 9) to "sept", d(1, 10) to "oct"), etiquetasEje(d(4, 7)..d(19, 10)))
        assertEquals("un mes que casi ha acabado no se escribe", listOf("ago", "sept", "oct"), textos(d(29, 7), d(19, 10)))
        assertEquals(12, textos(d(1, 1), d(31, 12)).size)
    }

    @Test fun enMasDeUnAnioSeDiceElAnio() {
        assertEquals(listOf("jul 2028", "ene 2029", "jul 2029", "ene 2030"), textos(d(10, 6, 2028), d(15)))
        assertEquals("en muchos años, cada año", listOf(d(18, 9, 2026) to "2026", d(1, 1, 2027) to "2027", d(1, 1, 2028) to "2028", d(1, 1, 2029) to "2029", d(1, 1, 2030) to "2030"), etiquetasEje(d(18, 9, 2026)..d(15)))
        assertEquals("un año que casi ha acabado no se escribe", listOf("2027", "2028", "2029", "2030"), textos(d(1, 12, 2026), d(15)))
    }

    @Test fun soloLasFechasQueCaben() {
        fun caben(vararg x: Float) = lasQueCaben(x.map { it to it + 30f }, separacion = 5f)
        assertEquals(listOf(0, 1, 2), caben(0f, 40f, 80f))
        assertEquals("la primera cede si se pisa con la segunda", listOf(1, 2, 3), caben(0f, 20f, 60f, 100f))
        assertEquals("se saltan por igual", listOf(0, 2, 4), caben(0f, 20f, 40f, 60f, 80f))
        assertEquals(listOf(0), caben(0f)); assertEquals(emptyList<Int>(), caben())
        assertEquals("si no caben ni dos, la última", listOf(1), caben(0f, 10f))
    }
}
