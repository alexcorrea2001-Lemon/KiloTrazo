package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.Ajustes
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.ui.calendario.CalendarioScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.calendario.CalendarioUi
import io.github.alexcorrea2001lemon.kilotrazo.ui.calendario.CalendarioViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.KiloTrazoTheme
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h900dp")
class CalendarioTest : BaseUi() {
    @get:Rule val compose = createComposeRule()
    private fun crearVm() = crear(CalendarioViewModel(pesos, medidas, ajustes, reloj))
    private suspend fun CalendarioViewModel.cuando(cumple: (CalendarioUi) -> Boolean = { true }) = ui.hasta { !it.cargando && cumple(it) }

    @Test fun losDiasConRegistros() = runBlocking {
        conPeso(12, 78_700); conPeso(15, 78_400); conMedida("cintura", 13, 8_450); conMedida("cintura", 15, 8_400)
        val u = crearVm().cuando()
        assertEquals(setOf(d(12), d(15)), u.conPeso)
        assertEquals(setOf(d(13), d(15)), u.conMedidas)
        assertEquals(d(15), u.hoy)
    }

    @Test fun elDiaElegidoEnsenaSusRegistros() = runBlocking {
        val id = conPeso(15, 78_400); conPeso(12, 78_700); conMedida("cintura", 15, 8_400)
        val vm = crearVm()
        vm.elegir(d(15))
        val e = vm.cuando { it.elegido != null }.elegido!!
        assertEquals("Viernes 15 de marzo de 2030", e.titulo)
        assertEquals(id, e.idPeso)
        assertEquals(listOf("Peso" to "78,4 kg", "Cintura" to "84,0 cm"), e.filas.map { it.nombre to it.valor })
        assertEquals("−0,3 kg", e.filas.first().diferencia)
        vm.elegir(null)
        assertNull(vm.cuando { it.elegido == null }.elegido)
    }

    @Test fun unDiaFuturoNoSeElige() = runBlocking {
        val vm = crearVm()
        vm.elegir(d(12)); vm.cuando { it.elegido != null }
        vm.elegir(d(16))
        assertEquals("Martes 12 de marzo de 2030", vm.cuando { it.elegido != null }.elegido!!.titulo)
    }

    @Test fun alBorrarDesapareceLaMarca() = runBlocking {
        val id = conPeso(12, 78_700)
        val vm = crearVm()
        vm.cuando { it.conPeso.isNotEmpty() }
        pesos.borrar(id)
        assertEquals(emptySet<LocalDate>(), vm.cuando { it.conPeso.isEmpty() }.conPeso)
    }

    @Test fun alPasarLaMedianocheCambiaHoy() = runBlocking {
        val vm = crearVm()
        vm.cuando()
        reloj.fecha = d(16)
        vm.alVolver()
        assertEquals(d(16), vm.cuando { it.hoy != d(15) }.hoy)
    }

    @Test fun seTocaUnDiaYSeApuntaConEsaFecha() {
        runBlocking { conPeso(12, 78_700) }
        var pedido: Pair<String?, LocalDate>? = null
        val vm = crearVm()
        compose.setContent { KiloTrazoTheme(Ajustes()) { CalendarioScreen(vm, PaddingValues(), alPeso = { id, f -> pedido = id to f }, alMedidas = {}, alDetalle = {}) } }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Marzo 2030").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Sábado 16 de marzo: día futuro").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Jueves 14 de marzo: sin registros").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Apuntar peso").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Apuntar peso").performSemanticsAction(SemanticsActions.OnClick) // el panel es otra ventana: aquí los toques no le llegan
        compose.waitForIdle()
        assertEquals(null to d(14), pedido)
    }

    @Test fun seCambiaDeMesYSeVuelveAHoy() {
        runBlocking { conPeso(12, 78_700) }
        val vm = crearVm()
        compose.setContent { KiloTrazoTheme(Ajustes()) { CalendarioScreen(vm, PaddingValues(), { _, _ -> }, {}, {}) } }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Marzo 2030").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Mes siguiente").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Mes anterior").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Febrero 2030").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Hoy").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Marzo 2030").fetchSemanticsNodes().isNotEmpty() }
    }
}
