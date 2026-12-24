package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.AjustesViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.AparienciaScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.bloqueo.LocalBloqueada
import io.github.alexcorrea2001lemon.kilotrazo.ui.comun.Dialogo
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.Logo
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h900dp")
class AjustesTest : BaseUi() {
    @get:Rule val compose = createComposeRule()

    @Test fun cambiarDeUnidadNoTocaLoGuardado() = runBlocking {
        conPeso(15, 78_400); conMedida("cintura", 15, 8_400)
        val vm = crear(AjustesViewModel(ajustes))
        vm.unidadPeso(UnidadPeso.LB); vm.unidadLongitud(UnidadLongitud.IN)
        ajustes.ajustes.hasta { it.unidadPeso == UnidadPeso.LB && it.unidadLongitud == UnidadLongitud.IN }
        assertEquals(78_400, db.pesos().volcar().single().gramos)
        assertEquals(8_400, db.medidas().volcar().single().decimasMm)
    }

    @Test fun losTresIconosSePuedenElegir() {
        val vm = crear(AjustesViewModel(ajustes))
        compose.setContent { AparienciaScreen(vm, alVolver = {}) }
        listOf("Báscula", "Silueta", "Cinta métrica").forEach { compose.onNodeWithText(it).performScrollTo() }
        compose.onNodeWithText("Silueta").performClick()
        compose.waitUntil(20_000) { runBlocking { ajustes.ajustes.first().icono } == Logo.SILUETA }
        compose.waitUntil(20_000) { runCatching { compose.onNodeWithText("Silueta").assertIsSelected() }.isSuccess }
    }

    @Test fun conLaAppBloqueadaNoSeVenLosDialogos() {
        var bloqueada by mutableStateOf(false)
        compose.setContent {
            CompositionLocalProvider(LocalBloqueada provides bloqueada) { Dialogo(onDismissRequest = {}, confirmButton = {}, text = { Text("78,4 kg") }) }
        }
        compose.waitUntil(20_000) { compose.onAllNodesWithText("78,4 kg").fetchSemanticsNodes().isNotEmpty() }
        bloqueada = true
        compose.waitUntil(20_000) { compose.onAllNodesWithText("78,4 kg").fetchSemanticsNodes().isEmpty() }
    }
}
