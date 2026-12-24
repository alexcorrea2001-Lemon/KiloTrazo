package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.percentOffset
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.Ajustes
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Cinta
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.EstadoCinta
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.KiloTrazoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h900dp-mdpi")
class CintaTest {
    @get:Rule val compose = createComposeRule()
    private var valor by mutableStateOf(784f)
    private val estado = EstadoCinta()
    private val avisos = mutableListOf<Int>()

    private fun poner(activa: Boolean = true, limites: IntRange = 20..5_000) = compose.setContent {
        KiloTrazoTheme(Ajustes()) {
            Cinta(valor, limites, { "${it / 10}" }, "Peso", "$valor", { avisos += it; valor = it.toFloat() }, Modifier.fillMaxWidth().height(172.dp), activa = activa, estado = estado)
        }
    }
    private fun deslizar(desde: Float, hasta: Float, ms: Long = 600) { compose.onNodeWithContentDescription("Peso").performTouchInput { swipe(percentOffset(desde, 0.5f), percentOffset(hasta, 0.5f), ms) }; compose.waitForIdle() }

    @Test fun haciaLaIzquierdaSubeYHaciaLaDerechaBaja() {
        poner()
        deslizar(0.8f, 0.4f)
        val arriba = valor
        assertTrue("$arriba", arriba > 790f)
        assertEquals("se para en una décima", arriba, arriba.toInt().toFloat())
        assertEquals("de una en una y sin repetir", (avisos.first()..avisos.last()).toList(), avisos)
        deslizar(0.3f, 0.8f)
        assertTrue("$valor", valor < arriba)
    }

    @Test fun noSaleDeLosLimites() {
        poner(limites = 780..790)
        deslizar(0.9f, 0.1f, 80)
        assertEquals(790f, valor)
    }

    @Test fun ocultaNoSeMueveNiDiceNada() {
        poner(activa = false)
        deslizar(0.8f, 0.2f)
        assertEquals(784f, valor)
        val s = compose.onNodeWithContentDescription("Peso").fetchSemanticsNode().config
        assertFalse(s.contains(SemanticsProperties.ProgressBarRangeInfo))
    }

    @Test fun talkBackLaMueveDePasoEnPaso() {
        poner()
        val info = compose.onNodeWithContentDescription("Peso").fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
        assertEquals("un paso es una décima", 1f, (info.range.endInclusive - info.range.start) / (info.steps + 1))
        compose.onNodeWithContentDescription("Peso").performSemanticsAction(SemanticsActions.SetProgress) { it(785f) }
        assertEquals(785f, valor)
    }

    @Test fun siElValorCambiaDesdeFueraLaCintaVaAEl() {
        poner()
        valor = 900f
        compose.waitForIdle()
        assertEquals(emptyList<Int>(), avisos)
        deslizar(0.6f, 0.5f)
        assertTrue("$valor", valor in 900f..915f)
    }

    /** Pulsar − o + con la cinta aún en marcha: manda el botón. */
    @Test fun unCambioDeFueraParaLaInercia() {
        poner()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Peso").performTouchInput { swipe(percentOffset(0.9f, 0.5f), percentOffset(0.2f, 0.5f), 60) }
        compose.mainClock.advanceTimeBy(48)
        compose.runOnUiThread { assertTrue("en marcha", estado.moviendo); estado.parar(); valor = 700f }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(700f, valor)
    }
}
