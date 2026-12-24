package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.Celda
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.FilaHoja
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.PesoHoja
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.TITULOS
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.aTexto
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.cabeceraValida
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.celdas
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.leerFilas
import io.github.alexcorrea2001lemon.kilotrazo.domain.sync.pesoHojaDe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class FilaPesoTest {
    private val hoy = LocalDate.of(2030, 3, 15)
    private val titulos = TITULOS.map { Celda(it) }
    private fun n(v: String) = Celda(v, esNumero = true)
    private fun t(v: String) = Celda(v)
    private fun leer(vararg c: Celda): FilaHoja = leerFilas(listOf(titulos, c.toList()), hoy).single()

    /** 47557 es el 15-3-2030 contando desde el 30-12-1899, como hacen las hojas de cálculo. */
    @Test fun loQueSeEscribeEsLoQueSeLee() {
        val casos = listOf(
            PesoHoja(hoy, LocalTime.of(8, 12), 78_400, "Antes de desayunar"), PesoHoja(LocalDate.of(1999, 12, 31), null, 78_401),
            PesoHoja(hoy, LocalTime.of(0, 0), 2_000, "=SUMA(1;2)"), PesoHoja(hoy, LocalTime.of(23, 59), 500_000, "a\nb"),
        )
        for (p in casos) assertEquals(FilaHoja(2, "x", p), leer(*p.celdas("x").toTypedArray()))
        for (m in 0 until 1440) { val p = PesoHoja(hoy, LocalTime.of(m / 60, m % 60), 80_000); assertEquals(p, leer(*p.celdas("x").toTypedArray()).peso) }
        assertEquals(listOf("47557", "0.341666666667", "78.4", "", "x"), PesoHoja(hoy, LocalTime.of(8, 12), 78_400).celdas("x").map { it.texto })
    }

    @Test fun admiteLoEscritoAMano() {
        val esperado = PesoHoja(hoy, LocalTime.of(8, 5), 78_450, "Hola")
        assertEquals(esperado, leer(t(" 15/3/2030 "), t("8:05"), t("78,45"), t(" Hola ")).peso)
        assertEquals(esperado, leer(t("15-03-2030"), t("08:05:59"), t("78.45 kg"), t("Hola")).peso)
        assertEquals(esperado.copy(hora = null, notas = ""), leer(t("2030-03-15"), t(""), n("78.45")).peso)
        assertEquals("fecha con hora en la misma celda", hoy, leer(n("47557.34"), t(""), n("78.4")).peso!!.fecha)
        assertEquals("una nota con pinta de número", "2024", leer(n("47557"), t(""), n("78.4"), n("2024")).peso!!.notas)
    }

    @Test fun loQueNoValeSeExplica() {
        fun error(vararg c: Celda) = leer(*c).let { assertNull(it.peso); it.error }
        assertEquals("falta la fecha", error(t(""), t(""), n("78")))
        assertEquals("falta el peso", error(n("47557"), t(""), t("")))
        assertEquals("la fecha «ayer» no se entiende", error(t("ayer"), t(""), n("78")))
        assertEquals("la fecha «30/2/2030» no se entiende", error(t("30/2/2030"), t(""), n("78")))
        assertEquals("la fecha «78» no se entiende", error(n("78"), t(""), n("78")))
        assertEquals("la fecha es futura", error(n("47558"), t(""), n("78")))
        assertEquals("el peso debe estar entre 2 y 500 kg", error(n("47557"), t(""), n("784")))
        assertEquals("el peso debe estar entre 2 y 500 kg", error(n("47557"), t(""), n("-78")))
        assertEquals("el peso «mucho» no se entiende", error(n("47557"), t(""), t("mucho")))
        assertEquals("el peso «#REF!» no se entiende", error(n("47557"), t(""), t("#REF!")))
        assertEquals("en una línea y corto", "el peso «setenta y ocho con c…» no se entiende", error(n("47557"), t(""), t("setenta y ocho\n con cuatro")))
        assertEquals("la hora «25:00» no se entiende", error(n("47557"), t("25:00"), n("78")))
        assertEquals("la hora «8» no se entiende", error(n("47557"), n("8"), n("78")))
        assertEquals("el peso «1e999999999» no se entiende", error(n("47557"), t(""), n("1e999999999")))
    }

    @Test fun lasFilasEnBlancoNoCuentanSalvoQueTenganIdentificador() {
        val filas = leerFilas(listOf(titulos, emptyList(), listOf(t(" ")), listOf(t(""), t(""), t(""), t(""), t("x")), PesoHoja(hoy, null, 78_000).celdas("")), hoy)
        assertEquals(listOf(FilaHoja(4, "x", vacia = true), FilaHoja(5, null, PesoHoja(hoy, null, 78_000))), filas)
    }

    @Test fun laCabeceraTieneQueSerLaSuya() {
        assertTrue(cabeceraValida(titulos))
        assertTrue(cabeceraValida(listOf("fecha", " HORA ", "peso (KG)", "Notas", "ID", "Cosas mías").map(::t)))
        assertFalse("columna insertada", cabeceraValida(listOf("Fecha", "Lugar", "Hora", "Peso (kg)", "Notas", "id").map(::t)))
        assertFalse(cabeceraValida(emptyList()))
    }

    @Test fun ideaYVueltaEnTexto() {
        for (p in listOf(PesoHoja(hoy, null, 78_400), PesoHoja(hoy, LocalTime.of(8, 12), 78_400, "a|b|c\n|"))) assertEquals(p, pesoHojaDe(p.aTexto()))
    }
}
