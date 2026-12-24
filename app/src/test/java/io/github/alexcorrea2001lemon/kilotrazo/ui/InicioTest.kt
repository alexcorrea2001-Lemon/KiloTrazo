package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DatosPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.inicio.InicioUi
import io.github.alexcorrea2001lemon.kilotrazo.ui.inicio.InicioViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.inicio.ResumenCorto
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class InicioTest : BaseUi() {
    private suspend fun inicio(cumple: (InicioUi) -> Boolean = { true }) =
        crear(InicioViewModel(pesos, ajustes, drive, reloj)).ui.hasta { !it.cargando && cumple(it) }

    @Test fun vacio() = runBlocking {
        val u = inicio()
        assertNull(u.ultimo)
        assertEquals("Apuntar el peso de hoy", u.textoBoton)
        assertNull(u.grafica)
    }

    @Test fun ultimoPesoYVariacionConSuFecha() = runBlocking {
        conPeso(12, 78_700); conPeso(15, 78_400)
        val u = inicio()
        assertEquals(listOf("78,4 kg", "Hoy, 8:00", "−0,3 kg desde el martes", "Editar el peso de hoy"), listOf(u.ultimo, u.fecha, u.variacion, u.textoBoton))
    }

    @Test fun conUnSoloPesoNoHayVariacion() = runBlocking {
        conPeso(12, 78_700)
        val u = inicio()
        assertNull(u.variacion)
        assertEquals("Apuntar el peso de hoy", u.textoBoton)
    }

    @Test fun ocultosYEnLibras() = runBlocking {
        conPeso(15, 78_400)
        ajustes.unidadPeso(UnidadPeso.LB)
        assertEquals("172,84 lb", inicio().ultimo)
        ajustes.modoDiscreto(true)
        assertEquals("•• lb", inicio().ultimo)
    }

    private suspend fun enFebrero(dia: Int, gramos: Int) = pesos.guardar(DatosPeso(LocalDate.of(2030, 2, dia), LocalTime.of(8, 0), gramos))

    @Test fun resumenDeLaSemanaYDelMes() = runBlocking {
        enFebrero(20, 80_000); conPeso(4, 79_000); conPeso(6, 78_800); conPeso(12, 78_700); conPeso(15, 78_400)
        val u = inicio()
        assertEquals(ResumenCorto("Media de esta semana", "78,6 kg", "−0,4 kg"), u.semana) // 78 550 − 78 900
        assertEquals(ResumenCorto("Media de este mes", "78,7 kg", "−1,3 kg"), u.mes) // 78 725 − 80 000
    }

    @Test fun sinPeriodoAnteriorNoHayDiferencia() = runBlocking {
        conPeso(15, 78_400)
        assertEquals(ResumenCorto("Media de esta semana", "78,4 kg", null), inicio().semana)
    }

    @Test fun sinRegistrosEstaSemanaSeDice() = runBlocking {
        conPeso(4, 79_000)
        assertEquals(ResumenCorto("Media de esta semana", "Sin registros", null), inicio().semana)
    }

    @Test fun laGraficaCubreTreintaDias() = runBlocking {
        enFebrero(13, 81_000); enFebrero(14, 80_500); conPeso(15, 78_400)
        val g = inicio().grafica!!
        assertEquals(LocalDate.of(2030, 2, 14)..d(15), g.rango)
        assertEquals(listOf(80_500, 78_400), g.tramos.map { it.valor })
    }

    @Test fun conUnSoloRegistroNoHayGrafica() = runBlocking {
        enFebrero(10, 81_000); conPeso(15, 78_400)
        assertNull(inicio().grafica)
    }

    @Test fun alCambiarElDiaCambiaLaSemana() = runBlocking {
        conPeso(15, 78_400)
        val vm = crear(InicioViewModel(pesos, ajustes, drive, reloj))
        vm.ui.hasta { it.semana?.media == "78,4 kg" }
        reloj.fecha = d(18)
        vm.alVolver()
        assertEquals("Sin registros", vm.ui.hasta { it.semana?.media != "78,4 kg" }.semana!!.media)
    }

    /** Con treinta días casi vacíos, los primeros registros quedarían amontonados en una esquina. */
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
