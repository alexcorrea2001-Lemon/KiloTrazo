package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DatosPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.inicio.CambioInicio
import io.github.alexcorrea2001lemon.kilotrazo.ui.inicio.InicioUi
import io.github.alexcorrea2001lemon.kilotrazo.ui.inicio.InicioViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class InicioTest : BaseUi() {
    private suspend fun inicio(cumple: (InicioUi) -> Boolean = { true }) =
        crear(InicioViewModel(pesos, ajustes, drive, reloj)).ui.hasta { !it.cargando && cumple(it) }

    @Test fun vacio() = runBlocking {
        val u = inicio()
        assertNull(u.ultimo)
        assertNull(u.cambio); assertTrue(u.anteriores.isEmpty())
    }

    @Test fun ultimoPesoYVariacionConSuFecha() = runBlocking {
        conPeso(12, 78_700); conPeso(15, 78_400)
        val u = inicio()
        assertEquals(listOf("78,4 kg", "Hoy, 8:00", "−0,3 kg desde el martes"), listOf(u.ultimo, u.fecha, u.variacion))
    }

    @Test fun conUnSoloPesoNoHayVariacion() = runBlocking {
        conPeso(12, 78_700)
        val u = inicio()
        assertNull(u.variacion); assertNull(u.cambio)
    }

    @Test fun ocultosYEnLibras() = runBlocking {
        conPeso(15, 78_400)
        ajustes.unidadPeso(UnidadPeso.LB)
        assertEquals("172,84 lb", inicio().ultimo)
        ajustes.modoDiscreto(true)
        assertEquals("•• lb", inicio().ultimo)
    }

    private suspend fun enMeses(hace: Long, gramos: Int) = pesos.guardar(DatosPeso(d(15).minusMonths(hace), LocalTime.of(8, 0), gramos))

    @Test fun losCuatroPesosDeAntesDelUltimo() = runBlocking {
        listOf(3 to 79_600, 5 to 79_400, 8 to 79_500, 10 to 79_000, 12 to 78_700, 15 to 78_400).forEach { (n, g) -> conPeso(n, g) }
        val u = inicio()
        assertEquals(listOf("78,7 kg", "79,0 kg", "79,5 kg", "79,4 kg"), u.anteriores.map { it.valor })
        assertEquals(listOf("12", "mar", "Martes", "−0,3 kg"), u.anteriores.first().let { listOf(it.dia, it.mes, it.cuando, it.diferencia) })
    }

    @Test fun loQueHaCambiadoEnSeisMeses() = runBlocking {
        enMeses(7, 82_000); enMeses(5, 81_000); enMeses(1, 80_500); conPeso(15, 78_400)
        assertEquals("desde el primer peso de esos seis meses", CambioInicio("En 6 meses", "−2,6 kg"), inicio().cambio)
    }

    @Test fun siSeEmpezoHacePocoElCambioDiceDesdeCuando() = runBlocking {
        conPeso(3, 79_000); conPeso(15, 78_400)
        assertEquals(CambioInicio("Desde el 3 mar", "−0,6 kg"), inicio().cambio)
    }

    @Test fun conUnSoloPesoEnSeisMesesNoSeInventaElCambio() = runBlocking {
        enMeses(9, 81_000); conPeso(15, 78_400)
        assertNull(inicio().cambio)
    }

    @Test fun alCambiarElDiaLaVentanaSeMueve() = runBlocking {
        enMeses(6, 81_000); enMeses(1, 80_500); conPeso(15, 78_400)
        val vm = crear(InicioViewModel(pesos, ajustes, drive, reloj))
        vm.ui.hasta { it.cambio?.valor == "−2,6 kg" }
        reloj.fecha = d(16)
        vm.alVolver()
        vm.ui.hasta { it.cambio?.valor == "−2,1 kg" } // el de hace seis meses y un día ya no entra
        Unit
    }

    @Test fun elImcSaleAlPonerLaAltura() = runBlocking {
        conPeso(15, 78_400)
        assertEquals(null to null, inicio().let { it.imc to it.altura })
        ajustes.altura(17_800)
        assertEquals("24,7" to "1,78 m", inicio { it.imc != null }.let { it.imc to it.altura })
        ajustes.modoDiscreto(true)
        assertEquals("•• y ••", inicio { it.imc == "••" }.let { "${it.imc} y ${it.altura}" })
    }
}
