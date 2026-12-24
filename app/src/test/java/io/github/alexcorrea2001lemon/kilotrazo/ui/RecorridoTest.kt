package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.FormularioPesoScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.FormularioPesoViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.HistorialScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.HistorialViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.inicio.InicioScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.inicio.InicioViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h900dp")
class RecorridoTest : BaseUi() {
    @get:Rule val compose = createComposeRule()

    private fun esperar(texto: String) = compose.waitUntil(10_000) { compose.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun apuntarVerBorrarYDeshacer() {
        var pantalla by mutableStateOf("peso")
        var ultimo: Deshacer? = null
        val form = crear(FormularioPesoViewModel(SavedStateHandle(), pesos, ajustes, reloj))
        val inicio = crear(InicioViewModel(pesos, ajustes, drive, reloj))
        val historial = crear(HistorialViewModel(pesos, ajustes, reloj))
        compose.setContent {
            when (pantalla) {
                "peso" -> FormularioPesoScreen(form, alVolver = { pantalla = "inicio" }, alGuardar = { _, d -> ultimo = d })
                "inicio" -> InicioScreen(inicio, PaddingValues(), {}, {}, {}, {}, {}, {}, {})
                else -> HistorialScreen(historial, PaddingValues(), {}, {}, alBorrar = { _, d -> ultimo = d })
            }
        }
        compose.waitUntil(20_000) { form.estado.value.cargado }
        compose.runOnUiThread { form.escribir("78,4") }
        compose.onNodeWithText("Guardar").performClick()
        esperar("Editar el peso de hoy")
        compose.onNodeWithContentDescription("Último peso: 78,4 kg").assertExists()
        pantalla = "historial"
        esperar("78,4 kg")
        val fila = compose.onNode(hasText("78,4 kg") and androidx.compose.ui.test.hasClickAction()).fetchSemanticsNode()
        val borrar = fila.config[SemanticsActions.CustomActions].single { it.label == "Borrar" }
        compose.runOnUiThread { borrar.action() }
        esperar("Aquí verás tu historial")
        assertTrue(runBlocking { deshacer.deshacer(ultimo!!) })
        esperar("78,4 kg")
    }

    @Test fun deslizarParaBorrarYDeshacerNoVuelveABorrar() {
        runBlocking { conPeso(14, 78_700); conPeso(15, 78_400) }
        var ultimo: Deshacer? = null
        val historial = crear(HistorialViewModel(pesos, ajustes, reloj))
        compose.setContent { HistorialScreen(historial, PaddingValues(), {}, {}, alBorrar = { _, d -> ultimo = d }) }
        esperar("78,4 kg")
        compose.onNode(hasText("78,4 kg") and androidx.compose.ui.test.hasClickAction()).performTouchInput { swipeLeft() }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("78,4 kg", substring = true).fetchSemanticsNodes().isEmpty() }
        compose.waitUntil(10_000) { ultimo != null }
        assertTrue(runBlocking { deshacer.deshacer(ultimo!!) })
        esperar("78,4 kg")
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        assertEquals(2, runBlocking { db.pesos().volcar() }.count { it.deletedAt == null })
    }
}
