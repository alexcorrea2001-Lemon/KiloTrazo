package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.Ajustes
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.PantallaTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.iconosOscuros
import io.github.alexcorrea2001lemon.kilotrazo.ui.nav.BarraPestanas
import io.github.alexcorrea2001lemon.kilotrazo.ui.nav.Rutas
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Acento
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.KiloTrazoTheme
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Tema
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.coloresDe
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h600dp-mdpi")
class PantallaTrazoTest {
    @get:Rule val compose = createComposeRule()

    private fun bajarHastaElFinal(conPanel: Boolean) {
        compose.setContent {
            KiloTrazoTheme(Ajustes()) {
                PantallaTrazo(PaddingValues(), arriba = { Text("Peso"); Spacer(Modifier.height(900.dp)) }, abajo = { Spacer(Modifier.height(900.dp)); Text("Final") }, conPanel = conPanel)
            }
        }
        compose.onNodeWithText("Final").performScrollTo().assertIsDisplayed()
    }

    @Test fun todoSeAlcanzaDeslizando() { bajarHastaElFinal(conPanel = true); compose.onNodeWithText("Peso").assertIsNotDisplayed() }

    @Test @Config(qualifiers = "w1100dp-h600dp-land-mdpi") fun enTabletCadaParteSeDeslizaSola() { bajarHastaElFinal(conPanel = false); compose.onNodeWithText("Peso").assertIsDisplayed() }

    /** La hora y la batería: oscuras sobre el color del trazo y, en el resto, según el tema. */
    @Test fun losIconosDelMovilSeVenSobreCadaFondo() {
        for (a in Acento.entries) for (t in listOf(Tema.CLARO, Tema.OSCURO, Tema.AMOLED)) {
            val c = coloresDe(t, a.color, tinte = false).second
            assertEquals("$a $t", listOf(true, t == Tema.CLARO), listOf(iconosOscuros(c, sobreTrazo = true), iconosOscuros(c, sobreTrazo = false)))
        }
    }

    @Test fun elBotonDeEnMedioApuntaYLasPestanasDicenCualEsLaElegida() {
        var ido = ""
        compose.setContent { KiloTrazoTheme(Ajustes()) { BarraPestanas(Rutas.HISTORIAL, { ido = it.nombre }, { ido = "apuntar" }) } }
        compose.onNodeWithText("Historial").assertIsSelected()
        compose.onNodeWithText("Calendario").assertIsNotSelected().performClick()
        assertEquals("Calendario", ido)
        compose.onNodeWithContentDescription("Apuntar peso").performClick()
        assertEquals("apuntar", ido)
    }
}
