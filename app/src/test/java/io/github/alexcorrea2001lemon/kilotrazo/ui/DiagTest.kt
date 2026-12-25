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

@RunWith(org.robolectric.ParameterizedRobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h900dp")
class DiagTest(private val n: Int) : BaseUi() {
    companion object { @JvmStatic @org.robolectric.ParameterizedRobolectricTestRunner.Parameters fun p() = (1..1500).map { arrayOf<Any>(it) } }
    @get:Rule val compose = createComposeRule()
    private fun esperar(texto: String) = compose.waitUntil(10_000) { compose.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun diag() {
        var paso = "inicio"; var formu: FormularioPesoViewModel? = null
        fun marca(p: String) { paso = p }
        try {
        var pantalla by mutableStateOf("peso")
        var ultimo: Deshacer? = null
        val form = crear(FormularioPesoViewModel(SavedStateHandle(), pesos, ajustes, reloj))
        formu = form
        val inicio = crear(InicioViewModel(pesos, ajustes, drive, reloj))
        val historial = crear(HistorialViewModel(pesos, ajustes, reloj))
        compose.setContent {
            when (pantalla) {
                "peso" -> FormularioPesoScreen(form, alVolver = { pantalla = "inicio" }, alGuardar = { _, d -> ultimo = d })
                "inicio" -> InicioScreen(inicio, PaddingValues(), {}, {}, {}, {}, {}, {}, {})
                else -> HistorialScreen(historial, PaddingValues(), {}, {}, alBorrar = { _, d -> ultimo = d })
            }
        }
        marca("cargar"); compose.waitUntil(20_000) { form.estado.value.cargado }
        compose.runOnUiThread { form.escribir("78,4") }
        compose.onNodeWithText("Guardar").performClick()
        marca("ver en Inicio"); compose.waitUntil(10_000) { compose.onAllNodesWithContentDescription("Último peso: 78,4 kg").fetchSemanticsNodes().isNotEmpty() }
        marca("ver en Historial"); pantalla = "historial"
        esperar("78,4 kg")
        val fila = compose.onNode(hasText("78,4 kg") and androidx.compose.ui.test.hasClickAction()).fetchSemanticsNode()
        val borrar = fila.config[SemanticsActions.CustomActions].single { it.label == "Borrar" }
        ultimo = null
        compose.runOnUiThread { borrar.action() }
        marca("borrado"); esperar("Aquí verás tu historial")
        compose.waitUntil(10_000) { ultimo != null }
        assertTrue(runBlocking { deshacer.deshacer(ultimo!!) })
        marca("deshecho"); esperar("78,4 kg")
        } catch (e: Throwable) {
            fun ver(n: androidx.compose.ui.semantics.SemanticsNode): String = n.config.toString().take(160) + n.children.joinToString("") { "\n  " + ver(it) }
            val textos = runCatching { compose.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes().joinToString { ver(it) } }.getOrElse { "$it" }
            throw AssertionError("PASO=$paso form=${formu?.estado?.value} filas=${runBlocking { db.pesos().volcar() }.size} vivas=${runBlocking { db.pesos().volcar() }.count { it.deletedAt == null }}\n$textos", e)
        }
    }
}
