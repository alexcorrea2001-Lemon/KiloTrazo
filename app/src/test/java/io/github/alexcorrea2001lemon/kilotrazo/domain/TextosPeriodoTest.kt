package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo.Anio
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo.Fechas
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo.Mes
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo.Semana
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo.Todo
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.etiquetasEje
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

    @Test fun fechasBajoLaGrafica() {
        assertEquals(listOf(d(1) to "1 mar", d(8) to "8 mar", d(15) to "15 mar"), etiquetasEje(d(1)..d(15)))
        assertEquals("sin repetir", listOf(d(1) to "1 mar", d(2) to "2 mar"), etiquetasEje(d(1)..d(2)))
        assertEquals(listOf(d(1) to "1 mar"), etiquetasEje(d(1)..d(1)))
        assertEquals("si son años, con el año", listOf("mar 2027", "ago 2028", "mar 2030"), etiquetasEje(d(1, 3, 2027)..d(1, 3, 2030)).map { it.second })
    }
}
