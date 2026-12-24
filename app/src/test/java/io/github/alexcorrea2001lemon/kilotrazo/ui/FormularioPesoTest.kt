package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.leerPeso
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.textoDecimas
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.AvisoForm
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.EstadoFormPeso
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.FormularioPesoViewModel
import java.time.LocalTime
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class FormularioPesoTest : BaseUi() {
    private suspend fun form(s: SavedStateHandle = SavedStateHandle()) =
        crear(FormularioPesoViewModel(s, pesos, ajustes, reloj)).also { vm -> vm.estado.hasta { it.cargado } }
    private fun FormularioPesoViewModel.texto() = estado.value.texto

    @Test fun parteDelUltimoValor() = runBlocking {
        conPeso(14, 78_700)
        val vm = form()
        assertEquals("78,7", vm.texto()); assertTrue(vm.estado.value.esSugerencia)
        assertEquals(787f, vm.estado.value.decimas)
        vm.escribir("80.5")
        assertEquals("80,5", vm.texto()); assertFalse(vm.estado.value.esSugerencia)
    }

    @Test fun masYMenosAjustanLaSugerencia() = runBlocking {
        conPeso(14, 78_700)
        val vm = form()
        vm.ajustar(-1); vm.ajustar(-1)
        assertEquals("78,5", vm.texto())
        vm.deslizar(792)
        assertEquals("79,2", vm.texto())
    }

    /** Sin ningún peso la cinta está en un punto cualquiera: guardarlo sin querer sería inventarse un registro. */
    @Test fun elPrimerPesoNoSeGuardaSinPonerlo() = runBlocking {
        val vm = form()
        assertEquals("" to 700f, vm.texto() to vm.estado.value.decimas)
        assertFalse(vm.estado.value.sePuedeGuardar)
        vm.ajustar(1)
        assertEquals("70,1", vm.texto())
        assertTrue(vm.estado.value.sePuedeGuardar)
    }

    @Test fun unPesoConDosDecimalesNoSeRedondeaAlAbrirlo() = runBlocking {
        val a = conPeso(15, 78_450)
        val vm = form()
        assertEquals("78,45" to 784.5f, vm.texto() to vm.estado.value.decimas)
        vm.guardar(); vm.hecho.hasta { true }
        assertEquals(78_450, db.pesos().obtener(a)!!.gramos)
    }

    @Test fun siHoyYaTienePesoLoEdita() = runBlocking {
        val a = conPeso(15, 78_400)
        val vm = form()
        assertEquals(a, vm.estado.value.id)
        vm.escribir("78,1"); vm.guardar(); vm.hecho.hasta { true }
        assertEquals(listOf(a to 78_100), db.pesos().volcar().map { it.id to it.gramos })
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
        vm.ajustar(1); vm.deslizar(785)
        assertTrue("ajustar o deslizar no lo descubre", vm.estado.value.tapado)
        vm.notas("en ayunas"); vm.guardar(); vm.hecho.hasta { true }
        assertEquals(78_400 to "en ayunas", db.pesos().obtener(a)!!.let { it.gramos to it.notas })
    }

    /** La cinta puede seguir por inercia mientras se guarda: lo que se ve y lo guardado son lo mismo. */
    @Test fun mientrasSeGuardaLaCintaNoCambiaElPeso() = runBlocking {
        conPeso(14, 78_700)
        val vm = form()
        vm.deslizar(786)
        vm.guardar(); vm.deslizar(792); vm.ajustar(1); vm.escribir("90")
        vm.hecho.hasta { true }
        assertEquals("78,6" to 78_600, vm.texto() to pesos.enFecha(d(15))!!.gramos)
    }

    @Test fun ocultoLaCintaNoDelataElPeso() = runBlocking {
        conPeso(15, 78_400); ajustes.modoDiscreto(true)
        val e = form().estado.value
        assertEquals(700f to 784f, e.posicionCinta to e.decimas)
    }

    @Test fun siSeOcultanLosValoresConElFormularioAbiertoSeTapa() = runBlocking {
        conPeso(15, 78_400)
        val vm = form()
        assertFalse(vm.estado.value.tapado)
        ajustes.modoDiscreto(true)
        vm.alVolver()
        assertTrue(vm.estado.hasta { it.discreto }.tapado)
    }

    @Test fun todoLoQueMarcaLaCintaSePuedeGuardar() = UnidadPeso.entries.forEach { u ->
        val l = EstadoFormPeso(unidad = u).limites
        for (x in listOf(l.first, l.last)) assertTrue("$x $u", leerPeso(textoDecimas(x), u).isSuccess)
        for (x in listOf(l.first - 1, l.last + 1)) assertTrue("$x $u", leerPeso(textoDecimas(x), u).isFailure)
    }
}
