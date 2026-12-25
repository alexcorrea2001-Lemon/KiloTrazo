package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.ajustes.Ajustes
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DatosPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.calendario.CalendarioScreen
import io.github.alexcorrea2001lemon.kilotrazo.ui.calendario.CalendarioUi
import io.github.alexcorrea2001lemon.kilotrazo.ui.calendario.CalendarioViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.calendario.PesoMes
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.PanelFechaHora
import io.github.alexcorrea2001lemon.kilotrazo.ui.theme.KiloTrazoTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h900dp")
// Con el dibujo simulado, lo que hay dentro de una hoja con solo las esquinas de arriba redondeadas no recibe los toques.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CalendarioTest : BaseUi() {
    @get:Rule val compose = createComposeRule()
    private fun crearVm() = crear(CalendarioViewModel(SavedStateHandle(), pesos, ajustes, reloj))
    private suspend fun CalendarioViewModel.cuando(cumple: (CalendarioUi) -> Boolean = { true }) = ui.hasta { !it.cargando && cumple(it) }

    @Test fun losDiasConPesoYElDeHoyElegido() = runBlocking {
        conPeso(12, 78_700); conPeso(15, 78_400); conMedida("cintura", 13, 8_450)
        val u = crearVm().cuando()
        assertEquals(setOf(d(12), d(15)), u.conPeso)
        assertEquals(d(15) to "78,4 kg", u.elegido.fecha to u.elegido.peso!!.valor)
    }

    @Test fun elDiaElegidoEnsenaSuPeso() = runBlocking {
        val id = conPeso(12, 78_700); conPeso(10, 79_000); ajustes.altura(17_800)
        val vm = crearVm()
        vm.elegir(d(12))
        val e = vm.cuando { it.elegido.fecha == d(12) }.elegido
        assertEquals("Martes 12 de marzo", e.titulo)
        assertEquals(listOf(id, "78,7 kg", "8:00", "−0,3 kg", "10 mar", "24,8"), e.peso!!.let { listOf(it.id, it.valor, it.hora, it.diferencia, it.anterior, it.imc) })
        vm.elegir(d(11))
        assertNull(vm.cuando { it.elegido.fecha == d(11) }.elegido.peso)
    }

    @Test fun debajoSalenLosDemasPesosDelMesQueSeVe() = runBlocking {
        conPeso(12, 78_700); conPeso(15, 78_400)
        pesos.guardar(DatosPeso(LocalDate.of(2030, 1, 9), LocalTime.of(8, 0), 79_500)); pesos.guardar(DatosPeso(LocalDate.of(2030, 1, 20), LocalTime.of(8, 0), 79_200))
        val vm = crearVm()
        assertEquals("sin el del día elegido, que ya está arriba", listOf("78,7 kg"), vm.cuando().delMes.map { it.valor })
        vm.verMes(YearMonth.of(2030, 1))
        val enero = vm.cuando { it.mes == YearMonth.of(2030, 1) }
        assertEquals(listOf("79,2 kg", "79,5 kg"), enero.delMes.map { it.valor })
        assertFalse("hoy no es de enero", enero.elegidoALaVista)
        vm.elegir(LocalDate.of(2030, 1, 9))
        assertTrue(vm.cuando { it.elegido.fecha.monthValue == 1 }.elegidoALaVista)
    }

    @Test fun elAnioLlevaElUltimoPesoDeCadaMes() = runBlocking {
        conPeso(12, 78_700); conPeso(15, 78_400); pesos.guardar(DatosPeso(LocalDate.of(2029, 11, 3), null, 80_000))
        val vm = crearVm()
        assertEquals(mapOf(YearMonth.of(2030, 3) to PesoMes("78,4", 2), YearMonth.of(2029, 11) to PesoMes("80,0", 1)), vm.cuando().porMes)
        ajustes.modoDiscreto(true)
        assertEquals(listOf("••", "••"), vm.cuando { u -> u.porMes.values.all { it.valor == "••" } }.porMes.values.map { it.valor })
    }

    @Test fun unDiaFuturoNoSeElige() = runBlocking {
        val vm = crearVm()
        vm.elegir(d(12)); vm.cuando { it.elegido.fecha == d(12) }
        vm.elegir(d(16))
        assertEquals(d(12), vm.cuando().elegido.fecha)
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
        assertEquals(d(16) to d(16), vm.cuando { it.hoy != d(15) }.let { it.hoy to it.elegido.fecha })
    }

    @Test fun seTocaUnDiaYSeApuntaConEsaFecha() {
        runBlocking { conPeso(12, 78_700) }
        var pedido: Pair<String?, LocalDate>? = null
        val vm = crearVm()
        compose.setContent { KiloTrazoTheme(Ajustes()) { CalendarioScreen(vm, PaddingValues(), alPeso = { id, f -> pedido = id to f }, alDetalle = {}) } }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Marzo 2030").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Sábado 16 de marzo: día futuro").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Jueves 14 de marzo: sin peso").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Jueves 14 de marzo").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Apuntar").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(null to d(14), pedido)
    }

    @Test fun seCambiaDeMesYSeVuelveAHoy() {
        runBlocking { conPeso(12, 78_700) }
        val vm = crearVm()
        compose.setContent { KiloTrazoTheme(Ajustes()) { CalendarioScreen(vm, PaddingValues(), { _, _ -> }, {}) } }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Marzo 2030").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Mes siguiente").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Mes anterior").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Febrero 2030").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Hoy").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Marzo 2030").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun alTocarElMesSeVeElAnioYSeSaltaAOtro() {
        runBlocking { pesos.guardar(DatosPeso(LocalDate.of(2028, 7, 8), null, 80_000)) }
        val vm = crearVm()
        compose.setContent { KiloTrazoTheme(Ajustes()) { CalendarioScreen(vm, PaddingValues(), { _, _ -> }, {}) } }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Marzo 2030").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Marzo 2030").performClick()
        compose.onNodeWithContentDescription("Abril 2030: aún no ha llegado").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Año anterior").performClick().performClick()
        compose.onNodeWithContentDescription("Junio 2028: sin pesos").assertExists()
        compose.onNodeWithContentDescription("Julio 2028: 80,0 kg, 1 peso").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Julio 2028").fetchSemanticsNodes().isNotEmpty() && compose.onAllNodesWithText("Pesos de julio").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Sábado 1 de julio: sin peso").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Sábado 1 de julio de 2028").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun lasFlechasPulsadasMuySeguidasNoVuelvenAtras() {
        val vm = crearVm()
        compose.setContent { KiloTrazoTheme(Ajustes()) { CalendarioScreen(vm, PaddingValues(), { _, _ -> }, {}) } }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Marzo 2030").fetchSemanticsNodes().isNotEmpty() }
        compose.mainClock.autoAdvance = false
        repeat(3) { compose.onNodeWithContentDescription("Mes anterior").performClick(); compose.mainClock.advanceTimeBy(200); Thread.sleep(30) }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Sin pesos en diciembre.").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Diciembre 2029").assertIsDisplayed()
        compose.onNodeWithText("Hoy").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Marzo 2030").fetchSemanticsNodes().isNotEmpty() }
    }

    /** En un móvil bajo o en horizontal, el mes se desplaza con lo demás: todo se alcanza. */
    @Test @Config(qualifiers = "w700dp-h360dp-land") fun enUnaPantallaBajaSeLlegaAlFinal() {
        runBlocking { conPeso(1, 79_600); conPeso(12, 78_700) }
        val vm = crearVm()
        compose.setContent { KiloTrazoTheme(Ajustes()) { CalendarioScreen(vm, PaddingValues(), { _, _ -> }, {}) } }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Marzo 2030").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("79,6 kg", substring = true).performScrollTo().assertIsDisplayed()
    }

    /** La ventana de «Fecha y hora»: el mismo calendario, con atajos. */
    @Test fun enFechaYHoraSeEligeElDiaSinOtraVentana() {
        var fecha by mutableStateOf(d(15))
        compose.setContent { KiloTrazoTheme(Ajustes()) { PanelFechaHora(fecha, null, d(15), setOf(d(12)), { fecha = it }, {}, {}) } }
        compose.onNodeWithText("Ese día ya tiene un peso").assertExists()
        compose.onNodeWithContentDescription("Martes 12 de marzo: con peso").performClick()
        compose.runOnIdle { assertEquals(d(12), fecha) }
        compose.onNodeWithContentDescription("Mes anterior").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Febrero 2030").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Ayer").performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Marzo 2030").fetchSemanticsNodes().isNotEmpty() }
        compose.runOnIdle { assertEquals(d(14), fecha) }
    }
}
