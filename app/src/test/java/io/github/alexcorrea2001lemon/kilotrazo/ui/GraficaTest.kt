package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.percentOffset
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.Ajustes
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Punto
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Tramo
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.TIPO_PESO
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Formato
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.Grafica
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.datosGrafica
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.descripcion
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.hayHueco
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.posicionX
import io.github.alexcorrea2001lemon.kilotrazo.ui.graficos.tramoCercano
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.KiloTrazoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GraficaTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    /** El simulador no dibuja solo, y la gráfica sabe dónde está cada punto cuando se dibuja. */
    private fun dibujar() {
        compose.waitForIdle()
        compose.runOnUiThread { compose.activity.window.decorView.let { v -> v.draw(Canvas(Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888))) } }
    }

    private fun datos(vararg p: Pair<Int, Int>, por: Agrupacion = Agrupacion.DIA, oculto: Boolean = false) =
        datosGrafica(p.map { Punto(d(it.first), it.second) }, d(1)..d(11), por, TIPO_PESO, Formato(oculto = oculto), hoy = d(15))
    private fun dia(n: Int) = Tramo(d(n), d(n), 78_000, 1)

    @Test fun laPosicionDependeDeLaFechaYNoDelOrden() {
        assertEquals(0f, posicionX(dia(1), d(1)..d(11)))
        assertEquals(0.5f, posicionX(dia(6), d(1)..d(11)))
        assertEquals(1f, posicionX(dia(11), d(1)..d(11)))
        assertEquals("un solo día, en el centro", 0.5f, posicionX(dia(6), d(6)..d(6)))
        assertEquals("una semana, en su mitad", 0.3f, posicionX(Tramo(d(1), d(7), 1, 1), d(1)..d(11)))
    }

    @Test fun masDeCatorceDiasSinRegistrosEsUnHueco() {
        assertFalse(hayHueco(dia(1), dia(15)))
        assertTrue(hayHueco(dia(1), dia(16)))
    }

    @Test fun soloEntraLoDelRangoYSinPasarDeHoy() {
        val g = datosGrafica(listOf(Punto(d(1), 79_000), Punto(d(15), 78_400)), d(4)..d(31), Agrupacion.DIA, TIPO_PESO, Formato(), hoy = d(15))
        assertEquals(listOf(d(15)), g.tramos.map { it.desde })
        assertEquals(d(4)..d(15), g.rango)
    }

    @Test fun lasSemanasPartidasDicenSoloSusDias() {
        val g = datosGrafica(listOf(Punto(d(1), 79_000), Punto(d(12), 78_400)), d(1)..d(31), Agrupacion.SEMANA, TIPO_PESO, Formato(), hoy = d(15))
        assertEquals(listOf(d(1) to d(3), d(11) to d(15)), g.tramos.map { it.desde to it.hasta })
    }

    @Test fun seTocaElPuntoMasCercano() {
        assertEquals(1, tramoCercano(0.55f, datos(1 to 79_000, 6 to 78_800, 11 to 78_700)))
        assertEquals(2, tramoCercano(0.95f, datos(1 to 79_000, 6 to 78_800, 11 to 78_700)))
        assertNull(tramoCercano(0.5f, datos()))
    }

    @Test fun talkBackCuentaLoImportante() {
        assertEquals(
            "Gráfica con 3 registros, del 1 mar 2030 al 11 mar 2030. Primero 79,0 kg, último 78,7 kg, mínimo 78,7 kg, máximo 79,0 kg.",
            descripcion(datos(1 to 79_000, 6 to 78_800, 11 to 78_700)),
        )
        assertTrue(descripcion(datos(1 to 79_000, 6 to 78_800, por = Agrupacion.SEMANA)).startsWith("Gráfica con 2 medias semanales"))
        assertEquals("Gráfica sin registros.", descripcion(datos()))
    }

    @Test fun conLosValoresOcultosNoSeCuentan() = assertFalse(descripcion(datos(1 to 79_000, 11 to 78_700, oculto = true)).contains("7[89]".toRegex()))

    @Test fun alTocarSeVeElValorConSuFecha() {
        compose.setContent { KiloTrazoTheme(Ajustes()) { Grafica(datos(1 to 79_000, 6 to 78_800, 11 to 78_700)) } }
        dibujar()
        compose.onNodeWithTag("lienzo").performTouchInput { click(percentOffset(0.97f, 0.5f)) }
        compose.onNodeWithText("78,7 kg · 11 mar 2030").assertExists()
        // El del medio solo se acierta si se conoce de verdad dónde se ha dibujado.
        compose.onNodeWithTag("lienzo").performTouchInput { click(percentOffset(0.55f, 0.5f)) }
        compose.onNodeWithText("78,8 kg · 6 mar 2030").assertExists()
    }

    @Test fun alDeslizarSigueAlDedo() {
        compose.setContent { KiloTrazoTheme(Ajustes()) { Grafica(datos(1 to 79_000, 6 to 78_800, 11 to 78_700)) } }
        dibujar()
        compose.onNodeWithTag("lienzo").performTouchInput { swipe(percentOffset(0.95f, 0.5f), percentOffset(0.1f, 0.5f), 300) }
        compose.onNodeWithText("79,0 kg · 1 mar 2030").assertExists()
    }

    @Test fun seDibujaConUnPuntoConVariosIgualesYVacia() {
        listOf(datos(6 to 78_000), datos(1 to 78_000, 2 to 78_000, 6 to 78_000), datos(6 to 78_000, oculto = true)).let { casos ->
            compose.setContent { KiloTrazoTheme(Ajustes()) { androidx.compose.foundation.layout.Column { casos.forEach { Grafica(it) }; Grafica(datos()) } } }
        }
        dibujar()
        compose.onAllNodesWithContentDescription("Gráfica con 1 registro", substring = true).assertCountEquals(2)
        compose.onNodeWithText("Sin registros").assertExists()
    }
}
