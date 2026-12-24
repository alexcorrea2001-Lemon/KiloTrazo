package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.Ajustes
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.PantallaTrazo
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.iconosOscuros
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
class BarraFijaTest {
    @get:Rule val compose = createComposeRule()

    private fun bajarHastaElFinal() {
        compose.setContent {
            KiloTrazoTheme(Ajustes()) {
                PantallaTrazo(PaddingValues(), cabecera = { Text("Peso"); Spacer(Modifier.height(900.dp)) }, hoja = { Spacer(Modifier.height(900.dp)); Text("Final") }, barra = { Text("Barra") })
            }
        }
        compose.onNodeWithText("Final").performScrollTo().assertIsDisplayed()
    }

    @Test fun laBarraSeQuedaArribaAlBajar() {
        bajarHastaElFinal()
        compose.onNodeWithText("Peso").assertIsNotDisplayed()
        compose.onNodeWithText("Barra").assertIsDisplayed()
    }

    @Test @Config(qualifiers = "w1100dp-h600dp-land-mdpi") fun enTabletTambien() {
        bajarHastaElFinal()
        compose.onNodeWithText("Barra").assertIsDisplayed()
    }

    /** La hora y la batería: claras sobre el azul noche, oscuras sobre la barra de color, y según el tema en el resto. */
    @Test fun losIconosDelMovilSeVenSobreCadaFondo() {
        for (a in Acento.entries) for (t in listOf(Tema.CLARO, Tema.OSCURO, Tema.AMOLED)) {
            val c = coloresDe(t, a.color, tinte = false).second
            assertEquals("$a $t", listOf(true, false, t == Tema.CLARO), listOf(iconosOscuros(c, conBarra = true, sobreCabecera = true), iconosOscuros(c, false, true), iconosOscuros(c, false, false)))
        }
    }
}
