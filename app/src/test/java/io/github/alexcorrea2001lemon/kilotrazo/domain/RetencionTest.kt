package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.copiasQueSobran
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.fechaDeCopia
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.nombreCopia
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class RetencionTest {
    private val hoy = LocalDateTime.of(2030, 3, 15, 21, 30, 5)

    @Test fun elNombreLlevaLaFecha() {
        assertEquals("KiloTrazo_copia_2030-03-15_21-30-05.kilotrazo", nombreCopia(hoy))
        assertEquals(hoy, fechaDeCopia(nombreCopia(hoy)))
        assertNull(fechaDeCopia("La buena.kilotrazo"))
        assertNull(fechaDeCopia("KiloTrazo_copia_2030-13-45_21-30-05.kilotrazo"))
    }

    @Test fun dosAniosDeCopiasDiarias() {
        val quedan = ArrayList<LocalDateTime>()
        for (n in 730L downTo 0L) { quedan += hoy.minusDays(n); quedan -= copiasQueSobran(quedan) { it }.toSet() }
        val dias = quedan.map { it.toLocalDate() }
        assertTrue("los 7 últimos días", (0L..6L).all { hoy.toLocalDate().minusDays(it) in dias })
        assertEquals("12 meses distintos", 12, dias.map { it.year to it.month }.toSet().size)
        assertTrue("${dias.size}", dias.size in 18..23)
    }

    @Test fun variasElMismoDiaYNombresCambiados() {
        val copias = listOf("a" to hoy, "b" to hoy.minusHours(2), "c" to null)
        assertEquals(listOf("b" to hoy.minusHours(2)), copiasQueSobran(copias) { it.second })
    }
}
