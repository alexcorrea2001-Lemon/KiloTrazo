package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.ui.formulario.FormularioMedidasViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class FormularioMedidasTest : BaseUi() {
    private suspend fun form(s: SavedStateHandle = SavedStateHandle()) =
        crear(FormularioMedidasViewModel(s, medidas, ajustes, reloj)).also { vm -> vm.estado.hasta { it.cargado } }
    private fun FormularioMedidasViewModel.campo(id: String) = estado.value.campos.first { it.tipoId == id }

    @Test fun soloSalenLasVisiblesEnSuOrden() = runBlocking {
        medidas.mostrarTipo("pecho", false)
        assertEquals(listOf("Cintura", "Cadera", "Brazo", "Muslo"), form().estado.value.campos.map { it.nombre })
    }

    @Test fun guardaSoloLasRellenas() = runBlocking {
        val vm = form()
        vm.escribir("cintura", "84"); vm.escribir("pecho", " "); vm.guardar(); vm.hecho.hasta { true }
        assertEquals(listOf("cintura" to 8_400), db.medidas().volcar().map { it.tipoId to it.decimasMm })
    }

    @Test fun elValorAnteriorSoloEsUnaReferencia() = runBlocking {
        conMedida("cintura", 10, 8_450)
        val c = form().campo("cintura")
        assertEquals("" to "84,5 cm", c.texto to c.anterior)
    }

    @Test fun lasDeHoySeCarganParaCorregirlas() = runBlocking {
        val a = conMedida("cintura", 15, 8_450)
        val vm = form()
        assertEquals("84,5", vm.campo("cintura").texto)
        vm.escribir("cintura", "84"); vm.guardar(); vm.hecho.hasta { true }
        assertEquals(listOf(a to 8_400), db.medidas().volcar().map { it.id to it.decimasMm })
    }

    @Test fun vaciarUnaYaGuardadaNoLaBorra() = runBlocking {
        val a = conMedida("cintura", 15, 8_450)
        val vm = form()
        vm.escribir("cintura", ""); vm.escribir("pecho", "101,5"); vm.guardar(); vm.hecho.hasta { true }
        assertEquals(8_450, db.medidas().obtener(a)!!.decimasMm)
        assertEquals(2, medidas.enFecha(d(15)).size)
    }

    @Test fun unErrorNoGuardaNada() = runBlocking {
        val vm = form()
        vm.escribir("cintura", "84"); vm.escribir("pecho", "999"); vm.guardar()
        vm.estado.hasta { e -> e.campos.any { it.error != null } }
        assertNotNull(vm.campo("pecho").error)
        assertEquals(0, db.medidas().volcar().size)
    }

    @Test fun unDiaOcupadoConservaLoEscritoYPregunta() = runBlocking {
        val a = conMedida("cintura", 10, 8_450)
        val vm = form()
        vm.escribir("cintura", "84"); vm.fecha(d(10))
        assertEquals("84", vm.campo("cintura").texto)
        vm.guardar()
        assertEquals(listOf("Cintura"), vm.estado.hasta { it.ocupadas.isNotEmpty() }.ocupadas)
        assertEquals(8_450, db.medidas().obtener(a)!!.decimasMm)
        vm.guardar(sustituir = true); vm.hecho.hasta { true }
        assertEquals(8_400, medidas.enFecha(d(10)).single().decimasMm)
    }

    @Test fun cambiarDeDiaYGuardarEnseguidaNoArrastraValores() = runBlocking {
        conMedida("cintura", 15, 8_450)
        val vm = form()
        vm.escribir("pecho", "101,5"); vm.fecha(d(10)); vm.guardar(); vm.hecho.hasta { true }
        assertEquals(listOf("pecho"), medidas.enFecha(d(10)).map { it.tipoId })
        assertEquals(8_450, medidas.enFecha(d(15)).single().decimasMm)
    }

    @Test fun dobleToqueYCierreDeLaApp() = runBlocking {
        val s = SavedStateHandle()
        form(s).escribir("cintura", "84")
        val vm = form(s)
        assertEquals("84", vm.campo("cintura").texto)
        vm.guardar(); vm.guardar(); vm.hecho.hasta { true }; vm.guardar()
        assertEquals(1, db.medidas().volcar().size)
    }

    @Test fun corregirUnaSolaMedida() = runBlocking {
        val a = conMedida("cintura", 10, 8_450)
        conMedida("pecho", 10, 10_150)
        medidas.mostrarTipo("cintura", false)
        val vm = form(SavedStateHandle(mapOf("id" to a)))
        assertEquals(listOf("Cintura" to "84,5"), vm.estado.value.campos.map { it.nombre to it.texto })
        assertEquals(d(10), vm.estado.value.fecha)
        vm.escribir("cintura", "84"); vm.fecha(d(9)); vm.guardar(); vm.hecho.hasta { true }
        val m = db.medidas().obtener(a)!!
        assertEquals(8_400 to d(9), m.decimasMm to m.fecha)
    }

    private suspend fun apuntar(tipo: String, valor: Int, hora: Int, notas: String) =
        medidas.guardar(d(15), java.time.LocalTime.of(hora, 0), mapOf(tipo to valor), notas)

    @Test fun anadirUnaMedidaNoTocaLasQueYaEstaban() = runBlocking {
        apuntar("cintura", 8_450, 7, "en ayunas"); apuntar("cadera", 9_800, 9, "tras correr")
        val antes = medidas.enFecha(d(15)).toSet()
        val vm = form()
        vm.escribir("pecho", "101,5"); vm.guardar(); vm.hecho.hasta { true }
        val despues = medidas.enFecha(d(15))
        assertEquals(antes, despues.filter { it.tipoId != "pecho" }.toSet())
        assertEquals(3, despues.size)
    }

    @Test fun alCambiarLasMedidasVisiblesElFormularioSeActualiza() = runBlocking {
        val vm = form()
        vm.escribir("cintura", "84")
        medidas.crearTipo("Gemelo"); medidas.mostrarTipo("muslo", false)
        val e = vm.estado.hasta { e -> e.campos.map { it.nombre } == listOf("Cintura", "Pecho", "Cadera", "Brazo", "Gemelo") }
        assertEquals("lo escrito se conserva", "84", e.campos.first().texto)
    }

    @Test fun trasCerrarseLaAppUnDiaOcupadoSiguePreguntando() = runBlocking {
        val a = conMedida("cintura", 10, 8_450)
        val s = SavedStateHandle()
        form(s).apply { escribir("cintura", "84"); fecha(d(10)) }
        val vm = form(s)
        vm.guardar()
        assertEquals(listOf("Cintura"), vm.estado.hasta { it.ocupadas.isNotEmpty() }.ocupadas)
        assertEquals(8_450, db.medidas().obtener(a)!!.decimasMm)
    }

    @Test fun conLosValoresOcultosNoSeEnsenanLosAnteriores() = runBlocking {
        conMedida("cintura", 10, 8_450); conMedida("pecho", 15, 10_150)
        ajustes.modoDiscreto(true)
        val campos = form().estado.value.campos
        assertEquals(listOf("", ""), campos.take(2).map { it.texto })
        assertEquals(listOf<String?>(null, null), campos.take(2).map { it.anterior })
    }

    @Test fun alPasarAPulgadasLoEscritoSigueSiendoLaMismaMedida() = runBlocking {
        val vm = form()
        vm.escribir("cintura", "84")
        ajustes.unidadLongitud(io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud.IN)
        vm.estado.hasta { it.campos.first().texto == "33,07" }
        vm.guardar(); vm.hecho.hasta { true }
        assertEquals(8_400, medidas.enFecha(d(15)).single().decimasMm)
    }

    @Test fun cambiarLaHoraSiAlcanzaALasDelDia() = runBlocking {
        apuntar("cintura", 8_450, 7, "")
        val vm = form()
        vm.hora(java.time.LocalTime.of(9, 30)); vm.guardar(); vm.hecho.hasta { true }
        assertEquals(java.time.LocalTime.of(9, 30), medidas.enFecha(d(15)).single().hora)
    }
}
