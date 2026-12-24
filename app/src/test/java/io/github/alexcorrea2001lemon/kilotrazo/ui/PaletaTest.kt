package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Acento
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Tema
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.coloresDe
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.contraste
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class PaletaTest {
    @Test fun elColorInicialEsElCoralDeLosIconos() {
        assertEquals(Acento.CORAL, Acento.POR_DEFECTO)
        assertEquals(0xFFFD6365, Acento.CORAL.argb)
        assertEquals(12, Acento.entries.size)
    }

    /** Los 12 colores y cualquier color propio, incluidos los más incómodos, en todos los temas y con el fondo teñido o no. */
    @Test fun todoSeLeeConCualquierColor() {
        val propios = listOf(Color.Black, Color.White, Color(0xFF1E2450), Color(0xFF7F7F7F), Color(0xFF0000FF), Color(0xFFFF0000), Color(0xFFFFFF00), Color(0xFF7A5C00))
        for (a in Acento.entries.map { it.color } + propios) for (t in listOf(Tema.CLARO, Tema.OSCURO, Tema.AMOLED)) for (tinte in listOf(false, true)) {
            val (e, c) = coloresDe(t, a, tinte)
            fun seLee(que: String, texto: Color, fondo: Color, minimo: Float = 4.5f) = contraste(texto, fondo).let { assertTrue("$que con $a en $t (tinte $tinte): $it", it >= minimo) }
            seLee("cabecera", c.sobreCabecera, c.cabecera); seLee("cabecera suave", c.cabeceraSuave, c.cabecera); seLee("botón de cabecera", c.sobreCabecera, c.cabeceraAlta)
            for (fondo in listOf(c.hoja, e.background, e.surfaceContainer, e.surfaceContainerHigh, e.surfaceContainerHighest)) {
                seLee("texto", e.onSurface, fondo); seLee("texto suave", c.textoSuave, fondo); seLee("botón de texto", e.primary, fondo)
            }
            seLee("error", e.error, c.hoja); seLee("error en tarjeta", e.error, e.surfaceContainer)
            seLee("sobre primario", e.onPrimary, e.primary); seLee("elegido", e.onSecondaryContainer, e.secondaryContainer); seLee("en pastilla", e.onPrimaryContainer, e.primaryContainer)
            seLee("botón principal", c.sobreTrazo, c.trazoInicio); seLee("cinta", c.sobreTrazo, c.trazoFin)
            seLee("trazo", c.trazoInicio, c.cabecera, 3f); seLee("trazo", c.trazoFin, c.cabecera, 3f)
            // La aguja se distingue de la cinta por sí misma o por su borde, y siempre de la hoja.
            for (t2 in listOf(c.trazoInicio, c.trazoFin)) assertTrue("aguja con $a en $t", maxOf(contraste(c.marcador, t2), contraste(c.marcador, c.sobreTrazo)) >= 3f)
            seLee("aguja", c.marcador, e.background, 3f)
            seLee("aviso", c.aviso, c.avisoFondo.compositeOver(e.background)); seLee("destacado", c.textoSuave, c.heroe)
        }
    }
}
