package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DatosPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Agrupacion
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.ClasePeriodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.Periodo
import io.github.alexcorrea2001lemon.kilotrazo.domain.calculo.TIPO_IMC
import io.github.alexcorrea2001lemon.kilotrazo.domain.registro.TIPO_PESO
import io.github.alexcorrea2001lemon.kilotrazo.ui.estadisticas.EstadisticasUi
import io.github.alexcorrea2001lemon.kilotrazo.ui.estadisticas.EstadisticasViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class EstadisticasTest : BaseUi() {
    private val marzo = Periodo.Mes(YearMonth.of(2030, 3))
    private val febrero = Periodo.Mes(YearMonth.of(2030, 2))
    private fun crearVm(estado: SavedStateHandle = SavedStateHandle()) = crear(EstadisticasViewModel(estado, pesos, ajustes, reloj))
    private suspend fun EstadisticasViewModel.cuando(cumple: (EstadisticasUi) -> Boolean = { true }) = ui.hasta { !it.cargando && cumple(it) }

    private suspend fun datos() {
        pesos.guardar(DatosPeso(LocalDate.of(2030, 2, 20), LocalTime.of(8, 0), 80_000))
        conPeso(4, 79_000); conPeso(6, 78_800); conPeso(12, 78_700); conPeso(15, 78_400)
    }

    @Test fun sinNingunRegistro() = runBlocking {
        val u = crearVm().cuando()
        assertEquals(emptyList<Pair<String, String>>(), u.tipos)
        assertNull(u.resumen)
    }

    @Test fun empiezaEnElMesDeHoyConElPeso() = runBlocking {
        datos()
        val u = crearVm().cuando()
        assertEquals(listOf(TIPO_PESO, marzo, Agrupacion.DIA, "Marzo 2030, hasta hoy"), listOf(u.tipo, u.periodo, u.agrupacion, u.titulo))
        assertEquals(listOf(TIPO_PESO to "Peso"), u.tipos)
    }

    @Test fun resumenDelMes() = runBlocking {
        datos()
        val r = crearVm().cuando().resumen!!
        assertEquals(listOf("78,7 kg", "78,4 kg", "15 mar 2030", "79,0 kg", "4 mar 2030", "−0,6 kg", 4), listOf(r.media, r.minimo, r.minimoFecha, r.maximo, r.maximoFecha, r.cambio, r.registros))
    }

    @Test fun seComparaConElAnteriorSalvoQueSeElijaOtro() = runBlocking {
        datos()
        val vm = crearVm()
        assertEquals(listOf("Febrero 2030", "−1,3 kg"), vm.cuando().comparado!!.let { listOf(it.titulo, it.diferenciaMedia) })
        vm.compararCon(Periodo.Semana(d(4)))
        assertEquals("−0,2 kg", vm.cuando { it.comparado?.titulo == "Del 4 al 10 de marzo" }.comparado!!.diferenciaMedia) // 78 725 − 78 900
        vm.compararCon(null)
        assertEquals("−1,3 kg", vm.cuando { it.comparado?.titulo == "Febrero 2030" }.comparado!!.diferenciaMedia)
    }

    @Test fun compararConUnPeriodoVacioNoInventaNada() = runBlocking {
        conPeso(15, 78_400)
        val c = crearVm().cuando().comparado!!
        assertNull(c.otro)
        assertNull(c.diferenciaMedia)
    }

    @Test fun moverNoPasaDeHoyNiDelPrimerRegistro() = runBlocking {
        datos()
        val vm = crearVm()
        assertEquals(listOf(true, false), vm.cuando().let { listOf(it.hayAnterior, it.haySiguiente) })
        vm.mover(1)
        vm.mover(-1)
        assertEquals(listOf(false, true), vm.cuando { it.periodo == febrero }.let { listOf(it.hayAnterior, it.haySiguiente) })
        vm.mover(-1)
        vm.mover(1)
        assertEquals(marzo, vm.cuando { it.periodo != febrero }.periodo)
    }

    @Test fun cambiarDeClaseDePeriodoReiniciaLaAgrupacion() = runBlocking {
        datos()
        val vm = crearVm()
        vm.cuando()
        vm.agrupar(Agrupacion.SEMANA)
        assertEquals(listOf(78_900, 78_550), vm.cuando { it.agrupacion == Agrupacion.SEMANA }.grafica!!.tramos.map { it.valor })
        vm.clase(ClasePeriodo.ANIO)
        assertEquals(Agrupacion.DIA, vm.cuando { it.periodo == Periodo.Anio(2030) }.agrupacion) // del 1 de enero al 15 de marzo: 74 días
    }

    @Test fun desdeElPrimerRegistro() = runBlocking {
        datos()
        val vm = crearVm()
        val g = vm.cuando().global!!
        assertEquals(listOf("−1,6 kg", "−2,0 %", "20 feb 2030", null), listOf(g.desdeInicio, g.porcentaje, g.primeraFecha, g.respectoAyer))
        conPeso(14, 78_700)
        assertEquals("−0,3 kg", vm.cuando { it.global?.respectoAyer != null }.global!!.respectoAyer)
    }

    @Test fun sobreviveAlCierre() = runBlocking {
        datos(); ajustes.altura(17_800)
        val estado = SavedStateHandle()
        val vm = crearVm(estado)
        vm.tipo(TIPO_IMC); vm.periodo(febrero); vm.compararCon(Periodo.Anio(2029))
        val u = crearVm(estado).cuando()
        assertEquals(listOf(TIPO_IMC, febrero, "2029"), listOf(u.tipo, u.periodo, u.comparado!!.titulo))
    }

    @Test fun seAbreConElPeriodoPedidoDesdeInicio() = runBlocking {
        datos()
        assertEquals(Periodo.Semana(d(11)), crearVm(SavedStateHandle(mapOf("periodo" to "S_2030-03-11"))).cuando().periodo)
    }

    @Test fun alPasarLaMedianocheCambiaElMes() = runBlocking {
        datos()
        val vm = crearVm()
        vm.cuando()
        reloj.fecha = LocalDate.of(2030, 4, 1)
        vm.alVolver()
        val u = vm.cuando { it.periodo != marzo }
        assertEquals("Abril 2030, hasta hoy", u.titulo)
        assertNull(u.resumen)
        assertTrue(u.hayAnterior)
        assertFalse(u.haySiguiente)
    }

    @Test fun conLosValoresOcultosNoSeVeNinguno() = runBlocking {
        datos(); ajustes.modoDiscreto(true)
        val u = crearVm().cuando { it.resumen?.media == "•• kg" }
        assertFalse((u.resumen.toString() + u.comparado + u.global).contains(Regex("\\d+,\\d")))
    }

    @Test fun elImcEsUnaOpcionMasSiSeSabeLaAltura() = runBlocking {
        datos(); ajustes.altura(17_800)
        val vm = crearVm()
        assertEquals(listOf(TIPO_PESO to "Peso", TIPO_IMC to "IMC"), vm.cuando { it.tipos.size == 2 }.tipos)
        vm.tipo(TIPO_IMC)
        val u = vm.cuando { it.tipo == TIPO_IMC }
        // 78 725 g de media, 78 400 y 79 000 g entre 1,78²; −1 275 g respecto a febrero.
        assertEquals(listOf("24,8", "24,7", "24,9", "−0,2", "−0,4"), listOf(u.resumen!!.media, u.resumen!!.minimo, u.resumen!!.maximo, u.resumen!!.cambio, u.comparado!!.diferenciaMedia))
    }

    @Test fun alQuitarLaAlturaVuelveAPeso() = runBlocking {
        datos(); ajustes.altura(17_800)
        val vm = crearVm()
        vm.tipo(TIPO_IMC); vm.cuando { it.tipo == TIPO_IMC }
        ajustes.altura(null)
        assertEquals(TIPO_PESO, vm.cuando { it.tipos.size == 1 }.tipo)
    }
}
