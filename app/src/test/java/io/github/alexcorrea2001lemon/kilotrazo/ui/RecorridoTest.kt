package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DatosPeso
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.Deshacer
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.FormularioPesoScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.FormularioPesoViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.DetalleScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.DetalleViewModel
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
import java.time.LocalDate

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
                "inicio" -> InicioScreen(inicio, PaddingValues(), {}, {}, {}, {}, {}, {}, {}, {})
                else -> HistorialScreen(historial, PaddingValues(), {}, {}, alBorrar = { _, d -> ultimo = d })
            }
        }
        compose.waitUntil(20_000) { form.estado.value.cargado }
        compose.runOnUiThread { form.escribir("78,4") }
        compose.onNodeWithText("Guardar").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithContentDescription("Último peso: 78,4 kg").fetchSemanticsNodes().isNotEmpty() }
        pantalla = "historial"
        esperar("78,4 kg")
        val fila = compose.onNode(hasText("78,4 kg") and androidx.compose.ui.test.hasClickAction()).fetchSemanticsNode()
        val borrar = fila.config[SemanticsActions.CustomActions].single { it.label == "Borrar" }
        ultimo = null // si no, se podría deshacer el apuntado en vez del borrado
        compose.runOnUiThread { borrar.action() }
        esperar("Aquí verás tu historial")
        compose.waitUntil(10_000) { ultimo != null }
        assertTrue(runBlocking { deshacer.deshacer(ultimo!!) })
        esperar("78,4 kg")
    }

    @Test fun elHistorialSaltaAOtroAnioYBuscaDetrasDeLaLupa() {
        runBlocking {
            (1L..40).forEach { n -> pesos.guardar(DatosPeso(d(15).minusDays(n), null, 78_000 + n.toInt() * 10)) }
            pesos.guardar(DatosPeso(LocalDate.of(2027, 9, 18), null, 82_000, "En casa de Ana"))
        }
        val historial = crear(HistorialViewModel(pesos, ajustes, reloj))
        compose.setContent { HistorialScreen(historial, PaddingValues(), {}, {}, { _, _ -> }) }
        esperar("78,01 kg")
        assertTrue(compose.onAllNodesWithText("82,0 kg", substring = true).fetchSemanticsNodes().isEmpty())
        compose.onNodeWithContentDescription("Ir a 2027").performClick()
        esperar("82,0 kg")
        compose.onNodeWithContentDescription("Buscar").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("ana")
        compose.waitUntil(10_000) { compose.onAllNodesWithText("78,", substring = true).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithContentDescription("Cerrar la búsqueda").performClick()
        esperar("78,")
        // Al cambiar el orden se empieza por arriba, y lo que se borra arriba del todo vuelve a verse al deshacer.
        compose.onNodeWithContentDescription("Orden: primero lo más reciente").performClick()
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithText("82,0 kg", substring = true).assertIsDisplayed() }.isSuccess }
        compose.onNodeWithContentDescription("Orden: primero lo más antiguo").performClick()
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithText("78,01 kg", substring = true).assertIsDisplayed() }.isSuccess }
        val u = runBlocking { pesos.borrar(pesos.enFecha(d(14))!!.id) }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("78,01 kg", substring = true).fetchSemanticsNodes().isEmpty() }
        assertTrue(runBlocking { deshacer.deshacer(u) })
        compose.waitUntil(10_000) { runCatching { compose.onNodeWithText("78,01 kg", substring = true).assertIsDisplayed() }.isSuccess }
    }

    @Test fun borrarDesdeUnPesoLoRecogeYVuelve() {
        val id = runBlocking { conPeso(15, 78_400) }
        var ultimo: Deshacer? = null
        var vuelto = false
        val vm = crear(DetalleViewModel(SavedStateHandle(mapOf("id" to id)), pesos, ajustes, reloj))
        compose.setContent { DetalleScreen(vm, { vuelto = true }, {}, { _, d -> ultimo = d }) }
        compose.waitUntil(10_000) { compose.onAllNodesWithContentDescription("Peso: 78,4 kg").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Borrar").performClick()
        compose.waitUntil(10_000) { vuelto && ultimo != null }
        assertTrue(runBlocking { deshacer.deshacer(ultimo!!) })
        assertEquals(78_400, runBlocking { pesos.enFecha(d(15)) }!!.gramos)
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
