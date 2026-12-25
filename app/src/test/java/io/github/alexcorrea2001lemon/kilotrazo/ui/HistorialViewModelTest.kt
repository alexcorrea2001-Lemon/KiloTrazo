package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaLocal
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DatosPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.DetalleViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.HistorialViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.VecinoUi
import io.github.alexcorrea2001lemon.kilotrazo.ui.papelera.PapeleraViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class HistorialViewModelTest : BaseUi() {
    private fun historial() = crear(HistorialViewModel(pesos, ajustes, reloj))
    private suspend fun HistorialViewModel.filas(n: Int) = ui.hasta { u -> !u.cargando && u.anios.sumOf { it.filas.size } == n }.anios.flatMap { it.filas }

    @Test fun filasConSuDiferencia() = runBlocking {
        conPeso(12, 78_700); conPeso(15, 78_400); conMedida("cintura", 13, 8_450)
        assertEquals(
            listOf(Triple("Peso", "78,4 kg", "−0,3 kg"), Triple("Peso", "78,7 kg", null)),
            historial().filas(2).map { Triple(it.nombre, it.valor, it.diferencia) },
        )
    }

    @Test fun borrarYDeshacerDevuelveLaFila() = runBlocking {
        val a = conPeso(12, 78_700); conPeso(15, 78_400)
        val vm = historial()
        val antes = vm.filas(2)
        val u = vm.borrar(antes.first { it.id == a })
        vm.filas(1)
        assertTrue(deshacer.deshacer(u))
        assertEquals(antes, vm.filas(2))
    }

    @Test fun elFiltroSeAplicaYSeLimpia() = runBlocking {
        conPeso(12, 78_700); conPeso(15, 78_400)
        val vm = historial()
        vm.filtrar { it.copy(hasta = d(13)) }
        assertEquals("78,7 kg", vm.filas(1).single().valor)
        vm.limpiar()
        vm.filas(2)
        Unit
    }

    @Test fun elDetalleCuentaLosCambios() = runBlocking {
        val a = conPeso(12, 78_700)
        pesos.guardar(DatosPeso(d(12), null, 78_400, "corregido"), id = a)
        val u = crear(DetalleViewModel(SavedStateHandle(mapOf("id" to a)), pesos, ajustes, reloj)).ui.hasta { it != null && it.cambios.size >= 4 }!!
        assertEquals("78,4 kg", u.valor)
        val textos = u.cambios.map { it.texto }
        assertTrue(textos.toString(), "Peso: 78,7 kg → 78,4 kg" in textos)
        assertTrue(textos.toString(), "Hora: 8:00 → sin hora" in textos)
        assertTrue(textos.toString(), "Creado con 78,7 kg" in textos)
    }

    @Test fun elDetalleDiceDesdeQueFecha() = runBlocking {
        conPeso(11, 78_700); val a = conPeso(12, 78_400); conPeso(15, 78_000)
        val u = crear(DetalleViewModel(SavedStateHandle(mapOf("id" to a)), pesos, ajustes, reloj)).ui.hasta { it != null }!!
        assertEquals("−0,3 kg desde el 11 mar", u.variacion)
    }

    @Test fun elDetalleSenalaElDeAntesYElDeDespues() = runBlocking {
        conPeso(11, 78_700); val a = conPeso(12, 78_400); conPeso(15, 78_000)
        val vm = crear(DetalleViewModel(SavedStateHandle(mapOf("id" to a)), pesos, ajustes, reloj))
        val u = vm.ui.hasta { it != null }!!
        assertEquals(784f to listOf(VecinoUi("11 mar", "78,7 kg", 787f), VecinoUi("15 mar", "78,0 kg", 780f)), u.decimas to u.vecinos)
        ajustes.modoDiscreto(true)
        val oculto = vm.ui.hasta { it?.valor == "•• kg" }!!
        assertNull("la cinta lo delataría", oculto.decimas); assertEquals(listOf("•• kg", "•• kg"), oculto.vecinos.map { it.valor })
    }

    @Test fun seAgrupaPorAnios() = runBlocking {
        conPeso(12, 78_700); conPeso(15, 78_400)
        pesos.guardar(DatosPeso(LocalDate.of(2027, 9, 18), null, 82_000))
        val anios = historial().ui.hasta { u -> u.anios.sumOf { it.filas.size } == 3 }.anios
        assertEquals(listOf(2030 to 2, 2027 to 1), anios.map { it.anio to it.filas.size })
        assertEquals(listOf("18", "sept", "Sábado"), anios.last().filas.single().let { listOf(it.dia, it.mes, it.cuando) })
        assertEquals("Hoy", anios.first().filas.first().cuando)
    }

    @Test fun elDetalleDeAlgoBorradoSeCierra() = runBlocking {
        val a = conPeso(12, 78_700)
        val vm = crear(DetalleViewModel(SavedStateHandle(mapOf("id" to a)), pesos, ajustes, reloj))
        vm.ui.hasta { it != null }
        pesos.borrar(a)
        assertNull(vm.ui.hasta { it == null })
    }

    @Test fun laPapeleraDiceSiElDiaEstaOcupado() = runBlocking {
        val a = conPeso(15, 78_400)
        pesos.borrar(a)
        val b = conPeso(15, 78_100)
        val vm = crear(PapeleraViewModel(papelera, ajustes))
        val fila = vm.ui.hasta { !it.cargando && it.filas.size == 1 }.filas.single()
        assertEquals(listOf("78,4 kg", 30), listOf(fila.valor, fila.diasRestantes))
        vm.recuperar(a)
        assertEquals(a, vm.ui.hasta { it.ocupado != null }.ocupado)
        assertEquals(b, pesos.enFecha(d(15))!!.id)
        vm.recuperar(a, sustituir = true)
        assertEquals(b, vm.ui.hasta { u -> u.filas.singleOrNull()?.id == b }.filas.single().id)
        assertEquals(a, pesos.pesos().first().single().id)
    }

    /** Quien apuntó medidas en la 0.1 o la 0.2 las conserva, aunque ya no se vean. */
    @Test fun lasMedidasDeAntesNoSeVenPeroNoSePierden() = runBlocking {
        conPeso(15, 78_400); conMedida("cintura", 14, 8_400); val borrada = conMedida("pecho", 14, 10_150)
        medidas.borrar(borrada)
        assertEquals(1, historial().filas(1).size)
        assertEquals(0, crear(PapeleraViewModel(papelera, ajustes)).ui.hasta { !it.cargando }.filas.size)
        assertEquals(2, db.medidas().volcar().size)
        assertEquals(2, CopiaLocal(db, ajustes) {}.let { it.leer(it.exportar(1)) }.medidas.size)
    }

    @Test fun elDetalleDiceElImcSiSeSabeLaAltura() = runBlocking {
        val a = conPeso(15, 78_400)
        fun vm() = crear(DetalleViewModel(SavedStateHandle(mapOf("id" to a)), pesos, ajustes, reloj))
        assertNull(vm().ui.hasta { it != null }!!.imc)
        ajustes.altura(17_800)
        assertEquals("24,7", vm().ui.hasta { it?.imc != null }!!.imc)
    }
}
