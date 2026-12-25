package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.diaSemana
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.mesCorto
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoFecha
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.textoVariacion
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class TextosTest {
    /** Marzo de 2030; hoy es viernes 15. */
    private fun d(n: Int) = LocalDate.of(2030, 3, n)

    @Test fun laVariacionDiceDesdeCuando() {
        assertEquals("0,0 kg desde ayer", textoVariacion("0,0 kg", d(14), d(15)))
        assertEquals("−0,3 kg desde el martes", textoVariacion("−0,3 kg", d(12), d(15)))
        assertEquals("−0,3 kg desde el sábado", textoVariacion("−0,3 kg", d(9), d(15)))
    }

    @Test fun conUnaSemanaOMasSeDiceLaFecha() {
        assertEquals("−1,0 kg desde el 8 mar", textoVariacion("−1,0 kg", d(8), d(15)))
        assertEquals("y el año, solo si es otro", "−1,0 kg desde el 2 dic 2029", textoVariacion("−1,0 kg", LocalDate.of(2029, 12, 2), d(15)))
    }

    @Test fun elDiaDeLaSemanaParaElHistorial() {
        assertEquals(listOf("Hoy", "Ayer", "Miércoles"), listOf(15, 14, 13).map { diaSemana(d(it), d(15)) })
        assertEquals("sept", mesCorto(LocalDate.of(2030, 9, 1)))
    }

    @Test fun fechaYHora() {
        assertEquals("Hoy, 8:12", textoFecha(d(15), LocalTime.of(8, 12), d(15)))
        assertEquals("Ayer", textoFecha(d(14), null, d(15)))
        assertEquals("Martes 12 mar, 21:05", textoFecha(d(12), LocalTime.of(21, 5), d(15)))
        assertEquals("Lunes 31 dic 2029", textoFecha(LocalDate.of(2029, 12, 31), null, d(15)))
    }
}
