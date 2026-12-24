package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.AvisoForm
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.FormularioPesoViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class FormularioPesoTest : BaseUi() {
    private suspend fun form(s: SavedStateHandle = SavedStateHandle()) =
        crear(FormularioPesoViewModel(s, pesos, ajustes, reloj)).also { vm -> vm.estado.hasta { it.cargado } }
    private fun FormularioPesoViewModel.texto() = estado.value.texto
    private fun FormularioPesoViewModel.escribir(t: String) = t.forEach { teclear(it.toString()) }

    @Test fun parteDelUltimoValorYLaPrimeraCifraLoSustituye() = runBlocking {
        conPeso(14, 78_700)
        val vm = form()
        assertEquals("78,7", vm.texto()); assertTrue(vm.estado.value.esSugerencia)
        vm.teclear("8")
        assertEquals("8", vm.texto())
    }

    @Test fun masYMenosAjustanLaSugerencia() = runBlocking {
        conPeso(14, 78_700)
        val vm = form()
        vm.teclear("−"); vm.teclear("−")
        assertEquals("78,5", vm.texto())
        vm.teclear("⌫")
        assertEquals("78,", vm.texto())
    }

    @Test fun siHoyYaTienePesoLoEdita() = runBlocking {
        val a = conPeso(15, 78_400)
        val vm = form()
        assertEquals(a, vm.estado.value.id)
        vm.escribir("78,1"); vm.guardar(); vm.hecho.hasta { true }
        assertEquals(listOf(a to 78_100), db.pesos().volcar().map { it.id to it.gramos })
    }

    @Test fun tocarUnaCifraDejaCambiarSoloEsa() = runBlocking {
        conPeso(15, 78_400)
        val vm = form()
        vm.cursor(4); vm.teclear("⌫"); vm.teclear("6")
        assertEquals("78,6", vm.texto())
    }

    @Test fun guardaConLaFechaYLaHoraDeAhora() = runBlocking {
        val vm = form()
        vm.escribir("78,4"); vm.guardar(); vm.hecho.hasta { true }
        val p = pesos.enFecha(d(15))!!
        assertEquals(78_400 to LocalTime.of(8, 12), p.gramos to p.hora)
    }

    @Test fun aMedianocheGuardaLaFechaQueSeVe() = runBlocking {
        val vm = form()
        vm.escribir("78,4")
        reloj.fecha = d(16)
        vm.guardar(); vm.hecho.hasta { true }
        assertNotNull(pesos.enFecha(d(15)))
        assertNull(pesos.enFecha(d(16)))
    }

    @Test fun dobleToqueGuardaUnaVez() = runBlocking {
        val vm = form()
        vm.escribir("78,4")
        vm.guardar(); vm.guardar(); vm.hecho.hasta { true }; vm.guardar()
        assertEquals(1, db.pesos().volcar().size)
        assertNull(vm.estado.value.aviso)
    }

    @Test fun loEscritoSobreviveAlCierreDeLaApp() = runBlocking {
        conPeso(14, 78_700)
        val s = SavedStateHandle()
        form(s).apply { escribir("79,"); notas("tras el viaje"); fecha(d(10)) }
        val e = form(s).estado.value
        assertEquals(listOf("79,", "tras el viaje", d(10), false), listOf(e.texto, e.notas, e.fecha, e.esSugerencia))
    }

    @Test fun unCambioRaroSePregunta() = runBlocking {
        conPeso(14, 80_000)
        val vm = form()
        vm.escribir("8,05"); vm.guardar()
        val aviso = vm.estado.hasta { it.aviso != null }.aviso as AvisoForm.CambioRaro
        assertEquals(80_000, aviso.cercano.gramos)
        assertEquals(1, db.pesos().volcar().size)
        vm.guardar(confirmado = true); vm.hecho.hasta { true }
        assertEquals(8_050, pesos.enFecha(d(15))!!.gramos)
    }

    @Test fun unDiaOcupadoSePregunta() = runBlocking {
        val a = conPeso(10, 78_000)
        val vm = form()
        vm.escribir("78,4"); vm.fecha(d(10)); vm.guardar()
        assertEquals(a, (vm.estado.hasta { it.aviso != null }.aviso as AvisoForm.Ocupado).existente.id)
        assertEquals(78_000, pesos.enFecha(d(10))!!.gramos)
        vm.guardar(confirmado = true, sustituir = true); vm.hecho.hasta { true }
        assertEquals(78_400, pesos.enFecha(d(10))!!.gramos)
        assertNotNull(db.pesos().obtener(a)!!.deletedAt)
    }

    @Test fun cerrarElAvisoDejaSeguirEscribiendo() = runBlocking {
        conPeso(10, 78_000)
        val vm = form()
        vm.escribir("78,4"); vm.fecha(d(10)); vm.guardar()
        vm.estado.hasta { it.aviso != null }
        vm.cerrarAviso(); vm.fecha(d(9)); vm.guardar(); vm.hecho.hasta { true }
        assertEquals(78_400, pesos.enFecha(d(9))!!.gramos)
    }

    @Test fun alElegirOtroDiaLaHoraQuedaVacia() = runBlocking {
        val vm = form()
        vm.fecha(d(10)); assertNull(vm.estado.value.hora)
        vm.fecha(d(15)); assertEquals(LocalTime.of(8, 12), vm.estado.value.hora)
    }

    @Test fun unValorImposibleSeExplica() = runBlocking {
        val vm = form()
        vm.guardar()
        assertEquals("Escribe un valor", vm.estado.hasta { it.error != null }.error)
        vm.escribir("900")
        assertNull("al escribir se quita el error", vm.estado.value.error)
        vm.guardar()
        assertEquals("El peso debe estar entre 2 y 500 kg", vm.estado.hasta { it.error != null }.error)
        assertEquals(0, db.pesos().volcar().size)
    }

    @Test fun enLibras() = runBlocking {
        ajustes.unidadPeso(UnidadPeso.LB)
        val vm = form()
        vm.escribir("172,8"); vm.guardar(); vm.hecho.hasta { true }
        assertEquals(78_381, pesos.enFecha(d(15))!!.gramos)
    }

    @Test fun editarPorIdConservaFechaYHora() = runBlocking {
        val a = conPeso(10, 78_000)
        val vm = form(SavedStateHandle(mapOf("id" to a)))
        assertEquals(listOf("78,0", d(10), LocalTime.of(8, 0)), vm.estado.value.let { listOf(it.texto, it.fecha, it.hora) })
    }

    @Test fun apuntarElPesoDeAyerNoTocaElDeHoy() = runBlocking {
        val hoy = conPeso(15, 78_400)
        val vm = form()
        vm.fecha(d(14)); vm.escribir("78,7"); vm.guardar(); vm.hecho.hasta { true }
        assertEquals(hoy to 78_400, pesos.enFecha(d(15))!!.let { it.id to it.gramos })
        assertEquals(78_700, pesos.enFecha(d(14))!!.gramos)
    }

    @Test fun escribirYLuegoCambiarDeDiaTampoco() = runBlocking {
        conPeso(15, 78_400)
        val vm = form()
        vm.escribir("78,7"); vm.fecha(d(14)); vm.guardar(); vm.hecho.hasta { true }
        assertEquals(listOf(78_400, 78_700), pesos.pesos().hasta { it.size == 2 }.map { it.gramos })
    }

    @Test fun alElegirUnDiaConPesoSeCargaEse() = runBlocking {
        val a = conPeso(14, 78_700); val b = conPeso(15, 78_400)
        val vm = form()
        vm.fecha(d(14))
        assertEquals("78,7", vm.estado.hasta { it.id == a }.texto)
        vm.fecha(d(15))
        assertEquals("78,4", vm.estado.hasta { it.id == b }.texto)
    }

    @Test fun corregirUnRegistroConcretoSiPermiteMoverlo() = runBlocking {
        val a = conPeso(14, 78_700)
        val vm = form(SavedStateHandle(mapOf("id" to a)))
        vm.fecha(d(13)); vm.guardar(); vm.hecho.hasta { true }
        assertEquals(listOf(a to d(13)), db.pesos().volcar().map { it.id to it.fecha })
    }

    @Test fun corregirSoloLaNotaNoCambiaElValor() = runBlocking {
        val a = conPeso(15, 78_400)
        ajustes.unidadPeso(UnidadPeso.LB)
        val vm = form()
        vm.notas("en ayunas"); vm.guardar(); vm.hecho.hasta { true }
        assertEquals(78_400 to "en ayunas", db.pesos().obtener(a)!!.let { it.gramos to it.notas })
    }

    @Test fun conLosValoresOcultosNoSeEnsenaElUltimoPeso() = runBlocking {
        conPeso(14, 78_700)
        ajustes.modoDiscreto(true)
        assertEquals("", form().texto())
    }

    @Test fun alVolverAlDiaSiguienteHoyEsHoyYLaFechaNoCambia() = runBlocking {
        val vm = form()
        vm.escribir("78,4")
        reloj.fecha = d(16)
        vm.alVolver()
        assertEquals(listOf(d(16), d(15), "78,4"), vm.estado.value.let { listOf(it.hoy, it.fecha, it.texto) })
    }

    @Test fun conLosValoresOcultosSeCorrigeSinEnsenarNada() = runBlocking {
        val a = conPeso(15, 78_400)
        ajustes.modoDiscreto(true)
        val vm = form()
        assertTrue(vm.estado.value.tapado)
        vm.teclear("+"); vm.cursor(1)
        assertTrue("ajustar o tocar no lo descubre", vm.estado.value.tapado)
        vm.notas("en ayunas"); vm.guardar(); vm.hecho.hasta { true }
        assertEquals(78_400 to "en ayunas", db.pesos().obtener(a)!!.let { it.gramos to it.notas })
    }
}
