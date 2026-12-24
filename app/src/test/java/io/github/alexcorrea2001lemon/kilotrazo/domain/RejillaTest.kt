package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.diasDe
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.rejilla
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RejillaTest {
    private fun d(n: Int) = LocalDate.of(2030, 3, n)
    private val marzo = YearMonth.of(2030, 3)

    @Test fun marzoDe2030EmpiezaEnViernes() {
        val r = rejilla(marzo)
        assertEquals(5, r.size)
        assertTrue(r.all { it.size == 7 })
        assertNull(r[0][3])
        assertEquals(d(1), r[0][4])
        assertEquals(d(31), r[4][6])
    }

    @Test fun febreroBisiestoQueEmpiezaEnMartes() {
        val r = rejilla(YearMonth.of(2028, 2))
        assertNull(r[0][0])
        assertEquals(29, r.flatten().count { it != null })
        assertEquals((1..29).toList(), r.flatten().mapNotNull { it?.dayOfMonth })
    }

    @Test fun elMesMasCortoYElMasLargo() {
        assertEquals("febrero de 2027 empieza en lunes", 4, rejilla(YearMonth.of(2027, 2)).size)
        assertEquals("diciembre de 2029 empieza en sábado", 6, rejilla(YearMonth.of(2029, 12)).size)
    }

    private val dias = diasDe(marzo, hoy = d(15), conPeso = setOf(d(12), d(15)), conMedidas = setOf(d(13), d(15))).flatten().filterNotNull().associateBy { it.fecha }

    @Test fun marcasDistintasParaPesoYMedidas() {
        assertEquals(listOf(true, false), dias.getValue(d(12)).let { listOf(it.conPeso, it.conMedidas) })
        assertEquals(listOf(false, true), dias.getValue(d(13)).let { listOf(it.conPeso, it.conMedidas) })
        assertEquals(listOf(true, true), dias.getValue(d(15)).let { listOf(it.conPeso, it.conMedidas) })
        assertEquals(listOf(false, false), dias.getValue(d(14)).let { listOf(it.conPeso, it.conMedidas) })
    }

    @Test fun hoyYElFuturo() {
        assertTrue(dias.getValue(d(15)).esHoy)
        assertFalse(dias.getValue(d(15)).futuro)
        assertTrue(dias.getValue(d(16)).futuro)
    }

    @Test fun talkBackDiceQueHay() {
        assertEquals("Hoy, viernes 15 de marzo: peso y medidas", dias.getValue(d(15)).descripcion)
        assertEquals("Martes 12 de marzo: peso", dias.getValue(d(12)).descripcion)
        assertEquals("Miércoles 13 de marzo: medidas", dias.getValue(d(13)).descripcion)
        assertEquals("Jueves 14 de marzo: sin registros", dias.getValue(d(14)).descripcion)
        assertEquals("Sábado 16 de marzo: día futuro", dias.getValue(d(16)).descripcion)
    }
}
