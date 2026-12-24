package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion.ANIO
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion.DIA
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion.MES
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion.SEMANA
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Media
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Punto
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Tramo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.agrupar
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.diferencia
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.media
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.resumir
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Marzo de 2030: el 4 y el 11 son lunes; «hoy» es el viernes 15. */
class SerieTest {
    private fun d(n: Int) = LocalDate.of(2030, 3, n)
    // Desordenados a propósito.
    private val p = listOf(Punto(d(15), 78_400), Punto(d(4), 79_000), Punto(d(12), 78_700), Punto(d(6), 78_800))

    @Test fun porDiasSaleOrdenado() = assertEquals(listOf(d(4), d(6), d(12), d(15)), agrupar(p, DIA).map { it.desde })

    @Test fun semanas() = assertEquals(listOf(Tramo(d(4), d(10), 78_900, 2), Tramo(d(11), d(17), 78_550, 2)), agrupar(p, SEMANA))

    @Test fun meses() = assertEquals(
        listOf(Tramo(LocalDate.of(2030, 2, 1), LocalDate.of(2030, 2, 28), 80_000, 1), Tramo(d(1), d(31), 78_725, 4)),
        agrupar(p + Punto(LocalDate.of(2030, 2, 20), 80_000), MES),
    )

    @Test fun anios() = assertEquals(listOf(Tramo(LocalDate.of(2030, 1, 1), LocalDate.of(2030, 12, 31), 78_725, 4)), agrupar(p, ANIO))

    @Test fun laSemanaQueCruzaElAnioEsUnaSola() =
        assertEquals(1, agrupar(listOf(Punto(LocalDate.of(2029, 12, 31), 79_000), Punto(LocalDate.of(2030, 1, 6), 78_000)), SEMANA).size)

    @Test fun lasSemanasVaciasNoAparecen() = assertEquals(2, agrupar(listOf(Punto(d(1), 79_000), Punto(d(29), 78_000)), SEMANA).size)

    @Test fun laDiferenciaNoArrastraRedondeos() {
        assertEquals(17, diferencia(Media(100, 3), Media(100, 6)))
        assertEquals(16, Media(100, 3).valor - Media(100, 6).valor)
    }

    @Test fun lasMitadesSeRedondeanIgualAlSubirYAlBajar() {
        assertEquals(1, diferencia(Media(3, 2), Media(1, 1)))
        assertEquals(-1, diferencia(Media(1, 1), Media(3, 2)))
    }

    @Test fun semanaFrenteALaAnterior() =
        assertEquals(-350, diferencia(media(p.filter { it.fecha >= d(11) })!!, media(p.filter { it.fecha < d(11) })!!))

    @Test fun vacio() {
        assertNull(media(emptyList()))
        assertEquals(emptyList<Tramo>(), agrupar(emptyList(), MES))
    }

    @Test(timeout = 1_000) fun diezAniosDeRegistros() {
        val l = (0L until 3_650).map { Punto(d(1).plusDays(it), 78_000 + (it % 50).toInt()) }
        Agrupacion.entries.forEach { assertEquals(3_650, agrupar(l, it).sumOf { t -> t.n }) }
        assertEquals(3_650, resumir(l, l.first().fecha..l.last().fecha)!!.n)
    }
}
