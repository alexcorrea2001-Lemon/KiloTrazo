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
        assertNull(u.grafica); assertNull(u.cambio)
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

    @Test fun laGraficaCubreSeisMeses() = runBlocking {
        enMeses(7, 82_000); enMeses(5, 81_000); enMeses(1, 80_500); conPeso(15, 78_400)
        val u = inicio()
        assertEquals("desde el primer peso de esos seis meses", d(15).minusMonths(5)..d(15), u.grafica!!.rango)
        assertEquals(listOf(81_000, 80_500, 78_400), u.grafica!!.tramos.map { it.valor })
        assertEquals(CambioInicio("En 6 meses", "−2,6 kg"), u.cambio)
    }

    @Test fun siSeEmpezoHacePocoElCambioDiceDesdeCuando() = runBlocking {
        conPeso(3, 79_000); conPeso(15, 78_400)
        assertEquals(CambioInicio("Desde el 3 mar", "−0,6 kg"), inicio().cambio)
    }

    @Test fun conUnSoloPesoEnSeisMesesNoHayGraficaNiCambio() = runBlocking {
        enMeses(9, 81_000); conPeso(15, 78_400)
        assertEquals(null to null, inicio().let { it.grafica to it.cambio })
    }

    @Test fun alCambiarElDiaLaVentanaSeMueve() = runBlocking {
        enMeses(6, 81_000); enMeses(1, 80_500); conPeso(15, 78_400)
        val vm = crear(InicioViewModel(pesos, ajustes, drive, reloj))
        vm.ui.hasta { it.grafica?.tramos?.size == 3 }
        reloj.fecha = d(16)
        vm.alVolver()
        assertEquals("el de hace seis meses y un día ya no entra", 80_500, vm.ui.hasta { it.grafica?.tramos?.size == 2 }.grafica!!.tramos.first().valor)
    }

    /** Con seis meses casi vacíos, los primeros registros quedarían amontonados en una esquina. */
    @Test fun alPrincipioLaGraficaEmpiezaEnElPrimerRegistro() = runBlocking {
        conPeso(3, 79_000); conPeso(15, 78_400)
        assertEquals(d(3)..d(15), inicio().grafica!!.rango)
    }

    @Test fun laGraficaCubreAlMenosUnaSemana() = runBlocking {
        conPeso(14, 79_000); conPeso(15, 78_400)
        assertEquals(d(9)..d(15), inicio().grafica!!.rango)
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
