package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.domain.medida.UnidadLongitud
import io.github.alexcorrea2001lemon.kilotrazo.ui.altura.AlturaUi
import io.github.alexcorrea2001lemon.kilotrazo.ui.altura.AlturaViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class AlturaTest : BaseUi() {
    private fun crearVm(s: SavedStateHandle = SavedStateHandle()) = crear(AlturaViewModel(s, pesos, ajustes))
    private suspend fun AlturaViewModel.cuando(cumple: (AlturaUi) -> Boolean = { true }) = ui.hasta { !it.cargando && cumple(it) }
    private suspend fun guardada() = ajustes.ajustes.first().altura

    @Test fun sinMoverlaNoSeGuardaNada() = runBlocking {
        conPeso(15, 78_400)
        val vm = crearVm()
        val u = vm.cuando()
        assertEquals(listOf(170, false, null), listOf(u.pasos, u.elegida, u.imc))
        vm.guardar(); vm.hecho.hasta { true }
        assertNull(guardada())
    }

    @Test fun alMoverlaSeVeElImcYSeGuarda() = runBlocking {
        conPeso(15, 78_400)
        val vm = crearVm()
        vm.cuando()
        vm.mover(178)
        assertEquals("1,78 m" to "24,7", vm.cuando { it.elegida }.let { it.texto to it.imc })
        vm.guardar(); vm.hecho.hasta { true }
        assertEquals(17_800, guardada())
        crearVm().quitar(); ajustes.ajustes.hasta { it.altura == null }
        Unit
    }

    @Test fun enPiesNoSeRedondeaSiNoSeToca() = runBlocking {
        ajustes.altura(17_800); ajustes.unidadLongitud(UnidadLongitud.IN)
        val vm = crearVm()
        assertEquals(70 to "5′ 10″", vm.cuando().let { it.pasos to it.texto })
        vm.guardar(); vm.hecho.hasta { true }
        assertEquals(17_800, guardada())
        crearVm().apply { cuando { it.elegida }; mover(71); cuando { it.pasos == 71 }; guardar() }
        assertEquals(18_034, ajustes.ajustes.hasta { it.altura != 17_800 }.altura)
    }

    @Test fun ocultaNoSeEnsenaNiPorLaPosicionDeLaCinta() = runBlocking {
        ajustes.altura(18_500); ajustes.modoDiscreto(true)
        val u = crearVm().cuando { it.guardada }
        assertEquals(listOf(true, 170, false), listOf(u.oculta, u.pasos, u.elegida))
        assertFalse(u.toString().contains("1,85"))
    }

    @Test fun sobreviveAlCierreYNoSaleDeLosLimites() = runBlocking {
        val s = SavedStateHandle()
        crearVm(s).apply { cuando(); mover(400) }
        assertEquals(250, crearVm(s).cuando().pasos)
    }

    @Test fun dosToquesCierranUnaSolaVez() = runBlocking {
        val vm = crearVm()
        vm.cuando(); vm.mover(178); vm.cuando { it.elegida }
        vm.guardar(); vm.mover(190); vm.guardar(); vm.quitar()
        vm.hecho.hasta { true }
        assertNull("un segundo cierre se llevaría también la pantalla de detrás", kotlinx.coroutines.withTimeoutOrNull(500) { vm.hecho.first() })
        assertEquals(17_800, guardada())
    }
}
