package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.ajustarDecima
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.decimasDe
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.limpiarValor
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.textoDecimas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TecladoTest {
    @Test fun masYMenosMuevenUnaDecima() {
        assertEquals("78,5", ajustarDecima("78,4", 1))
        assertEquals("80,0", ajustarDecima("79,9", 1))
        assertEquals("conserva la centésima", "78,55", ajustarDecima("78,45", 1))
        assertEquals("0,0", ajustarDecima("0,0", -1))
        assertEquals("78,1", ajustarDecima("78,", 1))
    }

    @Test fun soloEntranCifrasYUnaComa() {
        assertEquals("78,4", limpiarValor("78.4"))
        assertEquals("78,4", limpiarValor(" 78,4 kg"))
        assertEquals("1102,31", limpiarValor("1102,3123"))
    }

    @Test fun deTextoADecimasYAlReves() {
        assertEquals("784.5", decimasDe("78,45")!!.toPlainString())
        assertEquals("780", decimasDe("78,")!!.toPlainString())
        assertNull(decimasDe(""))
        assertEquals("78,4", textoDecimas(784))
        assertEquals("80,0", textoDecimas(800))
    }
}
