package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion.ANIO
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion.DIA
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion.MES
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion.SEMANA
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.ClasePeriodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo.Anio
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo.Fechas
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo.Mes
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo.Semana
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo.Todo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.aTexto
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.agrupacionPara
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.agrupacionesPara
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.anterior
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.clase
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.convertir
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.enCurso
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.lunesDe
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.periodoDe
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.rango
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.siguiente
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.ventanaInicio
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PeriodoTest {
    private fun d(n: Int) = LocalDate.of(2030, 3, n)
    private val marzo = Mes(YearMonth.of(2030, 3))

    @Test fun laSemanaEmpiezaEnLunes() {
        assertEquals(d(11), lunesDe(d(11)))
        assertEquals(d(11), lunesDe(d(17)))
        assertEquals(LocalDate.of(2029, 12, 31), lunesDe(LocalDate.of(2030, 1, 6)))
    }

    @Test fun rangos() {
        assertEquals(d(11)..d(17), Semana(d(11)).rango(d(4), d(15)))
        assertEquals(d(1)..d(31), marzo.rango(d(4), d(15)))
        assertEquals(LocalDate.of(2030, 1, 1)..LocalDate.of(2030, 12, 31), Anio(2030).rango(d(4), d(15)))
        assertEquals(d(4)..d(15), Todo.rango(d(4), d(15)))
        assertEquals(d(2)..d(9), Fechas(d(2), d(9)).rango(d(4), d(15)))
    }

    @Test fun anteriores() {
        assertEquals(Semana(d(4)), Semana(d(11)).anterior())
        assertEquals(Mes(YearMonth.of(2030, 2)), marzo.anterior())
        assertEquals(Anio(2029), Anio(2030).anterior())
        assertEquals(Fechas(d(3), d(7)), Fechas(d(8), d(12)).anterior())
        assertNull(Todo.anterior())
    }

    @Test fun noSePasaDeHoy() {
        assertNull(Semana(d(11)).siguiente(d(15)))
        assertEquals(Semana(d(11)), Semana(d(4)).siguiente(d(15)))
        assertNull(marzo.siguiente(d(15)))
        assertNull(Anio(2030).siguiente(d(15)))
        assertEquals(Fechas(d(11), d(15)), Fechas(d(6), d(10)).siguiente(d(15)))
        assertNull(Fechas(d(8), d(15)).siguiente(d(15)))
        assertNull(Todo.siguiente(d(15)))
    }

    @Test fun enCursoSoloSiContieneHoy() {
        assertTrue(marzo.enCurso(d(15)))
        assertTrue(Semana(d(11)).enCurso(d(17)))
        assertFalse(Semana(d(4)).enCurso(d(15)))
        assertTrue(Anio(2030).enCurso(d(15)))
        assertFalse(Fechas(d(1), d(15)).enCurso(d(15)))
        assertFalse(Todo.enCurso(d(15)))
    }

    @Test fun agrupacionSegunElTamano() {
        assertEquals(DIA, agrupacionPara(d(1)..d(1).plusDays(91)))
        assertEquals(SEMANA, agrupacionPara(d(1)..d(1).plusDays(92)))
        assertEquals(SEMANA, agrupacionPara(d(1)..d(1).plusDays(730)))
        assertEquals(MES, agrupacionPara(d(1)..d(1).plusDays(731)))
    }

    @Test fun soloSeOfrecenLasAgrupacionesConSentido() {
        assertEquals(listOf(DIA), agrupacionesPara(d(11)..d(17)))
        assertEquals(listOf(DIA, SEMANA), agrupacionesPara(d(1)..d(31)))
        assertEquals(listOf(DIA, SEMANA, MES), agrupacionesPara(d(1)..d(1).plusDays(364)))
        assertEquals(listOf(DIA, SEMANA, MES, ANIO), agrupacionesPara(d(1)..d(1).plusDays(500)))
    }

    @Test fun seGuardaComoTextoYSeRecupera() {
        listOf(Semana(d(11)), marzo, Anio(2030), Todo, Fechas(d(1), d(15))).forEach { assertEquals(it, periodoDe(it.aTexto())) }
        listOf(null, "", "X", "M_", "M_2030-13", "F_2030-03-01", "S_ayer").forEach { assertNull(it, periodoDe(it)) }
    }

    @Test fun alCambiarDeClaseSeSigueEnLaMismaEpoca() {
        val hoy = d(15)
        fun Periodo.a(c: ClasePeriodo) = convertir(c, d(4), hoy)
        assertEquals("del mes en curso, la semana de hoy", Semana(d(11)), marzo.a(ClasePeriodo.SEMANA))
        assertEquals("de un mes pasado, su última semana", Semana(LocalDate.of(2029, 1, 29)), Mes(YearMonth.of(2029, 1)).a(ClasePeriodo.SEMANA))
        assertEquals(Anio(2029), Mes(YearMonth.of(2029, 5)).a(ClasePeriodo.ANIO))
        assertEquals(marzo, Todo.a(ClasePeriodo.MES))
        assertEquals(Todo, marzo.a(ClasePeriodo.TODO))
        assertEquals("sin pasar de hoy", Fechas(d(1), hoy), marzo.a(ClasePeriodo.FECHAS))
        assertEquals(ClasePeriodo.SEMANA, Semana(d(4)).clase)
    }

    @Test fun unaSemanaPasadaPerteneceAlMesDeSuLunes() {
        val hoy = d(15)
        val diciembre = Mes(YearMonth.of(2029, 12))
        val semana = diciembre.convertir(ClasePeriodo.SEMANA, d(1).minusYears(2), hoy)
        assertEquals(Semana(LocalDate.of(2029, 12, 31)), semana)
        assertEquals(diciembre, semana.convertir(ClasePeriodo.MES, d(1).minusYears(2), hoy))
        assertEquals(Anio(2029), semana.convertir(ClasePeriodo.ANIO, d(1).minusYears(2), hoy))
        assertEquals("la de hoy, al mes de hoy", marzo, Semana(LocalDate.of(2030, 2, 25)).convertir(ClasePeriodo.MES, d(1).minusYears(2), d(1)))
    }

    @Test fun inicioMiraSeisMeses() {
        val hace = { meses: Long -> d(15).minusMonths(meses) }
        assertEquals("desde el primer peso de esos seis meses", hace(5)..d(15), ventanaInicio(listOf(hace(40), hace(7), hace(5), d(14)), d(15)))
        assertEquals("el día justo entra", hace(6)..d(15), ventanaInicio(listOf(hace(6)), d(15)))
        assertEquals("al menos una semana", d(9)..d(15), ventanaInicio(listOf(d(14), d(15)), d(15)))
        assertEquals(d(9)..d(15), ventanaInicio(emptyList(), d(15)))
    }
}
