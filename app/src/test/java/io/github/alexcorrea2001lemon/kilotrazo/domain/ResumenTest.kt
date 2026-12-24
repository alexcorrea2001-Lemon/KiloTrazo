package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.DesdeInicio
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Punto
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.desdeInicio
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.respectoAyer
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.resumir
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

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

    @Test fun respectoAyerNecesitaLosDosDias() {
        assertNull(respectoAyer(p, d(15)))
        assertNull(respectoAyer(p, d(16)))
        assertEquals(-300, respectoAyer(p + Punto(d(14), 78_700), d(15)))
    }
}
