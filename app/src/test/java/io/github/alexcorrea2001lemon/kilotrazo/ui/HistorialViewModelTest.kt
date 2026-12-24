package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.DetalleViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.historial.HistorialViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.papelera.PapeleraViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class HistorialViewModelTest : BaseUi() {
    private fun historial() = crear(HistorialViewModel(pesos, medidas, ajustes, reloj))
    private suspend fun HistorialViewModel.filas(n: Int) = ui.hasta { u -> !u.cargando && u.meses.sumOf { it.filas.size } == n }.meses.flatMap { it.filas }

    @Test fun filasConSuDiferencia() = runBlocking {
        conPeso(12, 78_700); conPeso(15, 78_400); conMedida("cintura", 13, 8_450)
        assertEquals(
            listOf(Triple("Peso", "78,4 kg", "−0,3 kg"), Triple("Cintura", "84,5 cm", null), Triple("Peso", "78,7 kg", null)),
            historial().filas(3).map { Triple(it.nombre, it.valor, it.diferencia) },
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
        conPeso(12, 78_700); conMedida("cintura", 13, 8_450)
        val vm = historial()
        vm.filtrar { it.copy(texto = "cint") }
        assertEquals("Cintura", vm.filas(1).single().nombre)
        vm.limpiar()
        vm.filas(2)
        Unit
    }

    @Test fun elDetalleCuentaLosCambios() = runBlocking {
        val a = conPeso(12, 78_700)
        pesos.guardar(io.github.alexcorrea2001lemon.kilotrazo.data.repo.DatosPeso(d(12), null, 78_400, "corregido"), id = a)
        val u = crear(DetalleViewModel(SavedStateHandle(mapOf("id" to a)), pesos, medidas, ajustes, reloj)).ui.hasta { it != null && it.cambios.size >= 4 }!!
        assertEquals("78,4 kg", u.valor)
        val textos = u.cambios.map { it.texto }
        assertTrue(textos.toString(), "Peso: 78,7 kg → 78,4 kg" in textos)
        assertTrue(textos.toString(), "Hora: 8:00 → sin hora" in textos)
        assertTrue(textos.toString(), "Creado con 78,7 kg" in textos)
    }

    @Test fun elDetalleDiceDesdeQueFecha() = runBlocking {
        conPeso(11, 78_700); val a = conPeso(12, 78_400); conPeso(15, 78_000)
        val u = crear(DetalleViewModel(SavedStateHandle(mapOf("id" to a)), pesos, medidas, ajustes, reloj)).ui.hasta { it != null }!!
        assertEquals("−0,3 kg desde el 11 mar 2030", u.variacion)
    }

    @Test fun elDetalleDeAlgoBorradoSeCierra() = runBlocking {
        val a = conPeso(12, 78_700)
        val vm = crear(DetalleViewModel(SavedStateHandle(mapOf("id" to a)), pesos, medidas, ajustes, reloj))
        vm.ui.hasta { it != null }
        pesos.borrar(a)
        assertNull(vm.ui.hasta { it == null })
    }

    @Test fun laPapeleraDiceSiElDiaEstaOcupado() = runBlocking {
        val a = conPeso(15, 78_400)
        pesos.borrar(a)
        val b = conPeso(15, 78_100)
        val vm = crear(PapeleraViewModel(papelera, medidas, ajustes))
        val fila = vm.ui.hasta { !it.cargando && it.filas.size == 1 }.filas.single()
        assertEquals(listOf("Peso", "78,4 kg", 30), listOf(fila.nombre, fila.valor, fila.diasRestantes))
        vm.recuperar(a)
        assertEquals(a, vm.ui.hasta { it.ocupado != null }.ocupado)
        assertEquals(b, pesos.enFecha(d(15))!!.id)
        vm.recuperar(a, sustituir = true)
        assertEquals(b, vm.ui.hasta { u -> u.filas.singleOrNull()?.id == b }.filas.single().id)
        assertEquals(a, pesos.pesos().first().single().id)
    }
}
