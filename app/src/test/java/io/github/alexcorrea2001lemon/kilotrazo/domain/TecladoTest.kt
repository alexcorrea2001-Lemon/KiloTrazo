package io.github.alexcorrea2001lemon.kilotrazo.domain

import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.EdicionValor
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.ajustarDecima
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.teclear
import org.junit.Assert.assertEquals
import org.junit.Test

class TecladoTest {
    @Test fun escribeAlFinal() = assertEquals(EdicionValor("78,4", 4), teclear("78,", 3, "4"))
    @Test fun escribeEnMedio() = assertEquals(EdicionValor("178,4", 1), teclear("78,4", 0, "1"))
    @Test fun noAdmiteTresDecimales() = assertEquals(EdicionValor("78,45", 5), teclear("78,45", 5, "9"))
    @Test fun noAdmiteDosComas() = assertEquals("78,4", teclear("78,4", 4, ",").texto)
    @Test fun laComaEnMedioNoDejaTresDecimales() = assertEquals("7845", teclear("7845", 1, ",").texto)
    @Test fun laComaAlPrincipioPoneUnCero() = assertEquals(EdicionValor("0,", 2), teclear("", 0, ","))
    @Test fun borra() = assertEquals(EdicionValor("78", 2), teclear("78,", 3, "⌫"))
    @Test fun borrarSinNadaDelanteNoHaceNada() = assertEquals(EdicionValor("78", 0), teclear("78", 0, "⌫"))
    @Test fun sieteCaracteresComoMucho() = assertEquals("1102,31", teclear("1102,31", 0, "9").texto)
    @Test fun teclaDesconocidaNoHaceNada() = assertEquals("78", teclear("78", 2, "x").texto)
    @Test fun masYMenosMuevenUnaDecima() {
        assertEquals("78,5", ajustarDecima("78,4", 1))
        assertEquals("78,9", ajustarDecima("79", -1))
        assertEquals("78,55", ajustarDecima("78,45", 1))
    }
    @Test fun nuncaBajaDeCero() = assertEquals("0,0", ajustarDecima("", -1))
}
