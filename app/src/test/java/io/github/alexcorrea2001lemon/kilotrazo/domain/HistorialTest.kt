package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.data.db.MedidaEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.PesoEntity
import io.github.alexcorrea2001lemon.kilotrazo.data.db.TipoMedidaEntity
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.FiltroHistorial
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.TIPO_PESO
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.construirHistorial
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.filtrarHistorial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class HistorialTest {
    private fun d(n: Int, mes: Int = 3) = LocalDate.of(2030, mes, n)
    private fun peso(id: String, f: LocalDate, g: Int, notas: String = "") = PesoEntity(id, f, LocalTime.of(8, 0), g, notas, 1, 1)
    private fun medida(id: String, tipo: String, f: LocalDate, v: Int) = MedidaEntity(id, tipo, f, null, v, "", 1, 1)
    private fun tipo(id: String, nombre: String, orden: Int, visible: Boolean = true) = TipoMedidaEntity(id, nombre, id, orden, visible, true, 1, 1)

    private val filas = construirHistorial(
        pesos = listOf(peso("p15", d(15), 78_400), peso("p12", d(12), 78_700, "Después del médico, de viaje"), peso("p1", d(20, 2), 79_000)),
        medidas = listOf(medida("c13", "cintura", d(13), 8_450), medida("c15", "cintura", d(15), 8_400), medida("k15", "pecho", d(15), 10_150)),
        tipos = listOf(tipo("cintura", "Cintura", 0, visible = false), tipo("pecho", "Pecho", 1)),
    )
    private fun ids(f: FiltroHistorial = FiltroHistorial()) = filtrarHistorial(filas, f).flatMap { it.filas }.map { it.id }

    @Test fun laDiferenciaEsConElAnteriorDelMismoTipo() =
        assertEquals(mapOf("p15" to -300, "p12" to -300, "p1" to null, "c15" to -50, "c13" to null, "k15" to null), filas.associate { it.id to it.diferencia })

    @Test fun deLoMasRecienteALoMasAntiguoYElPesoPrimero() = assertEquals(listOf("p15", "c15", "k15", "c13", "p12", "p1"), ids())

    @Test fun ordenAscendente() {
        assertEquals(listOf("p1", "p12", "c13", "p15", "c15", "k15"), ids(FiltroHistorial(ascendente = true)))
        val dosAnios = filas + filas.first().copy(id = "viejo", fecha = LocalDate.of(2028, 5, 1))
        assertEquals(listOf(2028 to 1, 2030 to 6), filtrarHistorial(dosAnios, FiltroHistorial(ascendente = true)).map { it.anio to it.filas.size })
        assertEquals(listOf(2030, 2028), filtrarHistorial(dosAnios, FiltroHistorial()).map { it.anio })
    }

    @Test fun filtrarNoCambiaLasDiferencias() =
        assertEquals(-300, filtrarHistorial(filas, FiltroHistorial(desde = d(15))).single().filas.first().diferencia)

    @Test fun lasFechasLimiteEntran() = assertEquals(listOf("p15", "c15", "k15", "c13"), ids(FiltroHistorial(desde = d(13), hasta = d(15))))

    @Test fun porTipo() {
        assertEquals(listOf("p15", "p12", "p1"), ids(FiltroHistorial(tipos = setOf(TIPO_PESO))))
        assertEquals(listOf("c15", "k15", "c13"), ids(FiltroHistorial(tipos = setOf("cintura", "pecho"))))
    }

    @Test fun buscaEnNotasSinTildes() = assertEquals(listOf("p12"), ids(FiltroHistorial(texto = "  DESPUES del medico ")))

    @Test fun buscaPorNombreYPorFecha() {
        assertEquals(listOf("c15", "c13"), ids(FiltroHistorial(texto = "cintura")))
        assertEquals(listOf("p1"), ids(FiltroHistorial(texto = "febrero")))
        assertEquals(listOf("p1"), ids(FiltroHistorial(texto = "febrero de 2030")))
        assertEquals(listOf("p12"), ids(FiltroHistorial(texto = "12/03/2030")))
        assertEquals(listOf("p12"), ids(FiltroHistorial(texto = "12/3")))
        assertTrue(ids(FiltroHistorial(texto = "nada de esto")).isEmpty())
    }

    @Test fun losTiposOcultosSiguenConSuNombre() = assertEquals("Cintura", filas.first { it.id == "c15" }.nombre)
}
