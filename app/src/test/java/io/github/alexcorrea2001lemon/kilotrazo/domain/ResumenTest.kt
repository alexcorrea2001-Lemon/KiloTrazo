package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.DesdeInicio
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Punto
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Tira
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.desdeInicio
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.resumir
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.tiras
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ResumenTest {
    private fun d(n: Int) = LocalDate.of(2030, 3, n)
    private val p = listOf(Punto(d(15), 78_400), Punto(d(4), 79_000), Punto(d(12), 78_700), Punto(d(6), 78_800))

    @Test fun delMes() {
        val r = resumir(p, d(1)..d(31))!!
        assertEquals(78_725, r.media.valor)
        assertEquals(Punto(d(15), 78_400), r.minimo)
        assertEquals(Punto(d(4), 79_000), r.maximo)
        assertEquals(-600, r.cambio)
        assertEquals(4, r.n)
    }

    @Test fun losExtremosDelRangoCuentan() = assertEquals(2, resumir(p, d(4)..d(6))!!.n)

    @Test fun siSeRepiteElMinimoOElMaximoSeDiceElMasReciente() {
        assertEquals(d(9), resumir(listOf(Punto(d(5), 78_000), Punto(d(9), 78_000), Punto(d(7), 79_000)), d(1)..d(15))!!.minimo.fecha)
        assertEquals(d(9), resumir(listOf(Punto(d(9), 79_000), Punto(d(5), 79_000), Punto(d(7), 78_000)), d(1)..d(15))!!.maximo.fecha)
    }

    @Test fun unoSolo() {
        val r = resumir(p.take(1), d(1)..d(31))!!
        assertNull(r.cambio)
        assertEquals(1, r.n)
        assertNull(desdeInicio(p.take(1)))
    }

    @Test fun sinRegistrosEnElRango() = assertNull(resumir(p, d(20)..d(25)))

    @Test fun desdeElInicio() = assertEquals(DesdeInicio(Punto(d(4), 79_000), Punto(d(15), 78_400), -600, -8), desdeInicio(p))

    @Test fun dondeCaeLaMediaEntreElMasBajoYElMasAlto() {
        assertEquals(0.5f, resumir(listOf(Punto(d(1), 78_000), Punto(d(2), 80_000)), d(1)..d(31))!!.sitioMedia)
        assertEquals("78 725 entre 78 400 y 79 000", 0.5417f, resumir(p, d(1)..d(31))!!.sitioMedia!!, 0.001f)
        assertNull("todos iguales o uno solo: no hay barra", resumir(p.take(1), d(1)..d(31))!!.sitioMedia)
    }

    /** Las dos barras comparten escala: si no, no se podrían comparar a ojo. */
    @Test fun lasDosEpocasSeDibujanConLaMismaEscala() {
        val a = resumir(listOf(Punto(d(1), 70_000), Punto(d(2), 74_000)), d(1)..d(31))!!
        val b = resumir(listOf(Punto(d(1), 76_000), Punto(d(2), 80_000)), d(1)..d(31))!!
        val (x, y) = tiras(a, b) // de 70 000 a 80 000, con 1 000 de margen a cada lado
        listOf(1f / 12 to x.desde, 3f / 12 to x.media, 5f / 12 to x.hasta, 7f / 12 to y.desde, 9f / 12 to y.media, 11f / 12 to y.hasta).forEach { (e, z) -> assertEquals(e, z, 0.001f) }
        val igual = resumir(p.take(1), d(1)..d(31))!!
        assertEquals("un solo peso en los dos sitios", Tira(0.5f, 0.5f, 0.5f), tiras(igual, igual).first)
    }
}
