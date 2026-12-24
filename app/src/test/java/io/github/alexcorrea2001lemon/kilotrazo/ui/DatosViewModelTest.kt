package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CifradoCopia
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaInvalida
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiaLocal
import io.github.alexcorrea2001lemon.kilotrazo.data.copia.CopiasPrevias
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.ui.ajustes.DatosViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class DatosViewModelTest : BaseUi() {
    private val copia get() = CopiaLocal(db, ajustes) {}
    private val previas get() = CopiasPrevias(ctx) { ByteArray(32) { 7 } }
    private fun vm(s: SavedStateHandle = SavedStateHandle()) = crear(DatosViewModel(ctx, copia, previas, ajustes, reloj, s))
    private fun archivo() = File(tmp.root, "copia.kilotrazo").apply { createNewFile() }
    private suspend fun DatosViewModel.fin() = estado.hasta { !it.ocupado && (it.mensaje != null || it.porRestaurar != null || it.pideContrasena) }

    @Test fun conContrasenaSaleCifrada() = runBlocking {
        conPeso(15, 78_400)
        val f = archivo(); val vm = vm()
        vm.preparar("clave"); vm.guardar(Uri.fromFile(f))
        assertFalse(vm.fin().esError)
        assertTrue(CifradoCopia.estaCifrada(f.readBytes()))
    }

    /** Android puede cerrar la app mientras se elige dónde guardar: la contraseña se pierde. */
    @Test fun siSePierdeLaContrasenaNoSeGuardaNada() = runBlocking {
        conPeso(15, 78_400)
        val f = archivo(); val s = SavedStateHandle()
        vm(s).preparar("clave")
        val otra = vm(s)
        otra.guardar(Uri.fromFile(f))
        assertTrue(otra.fin().esError)
        assertEquals("nada sin proteger", 0L, if (f.exists()) f.length() else 0L)
        assertNull("no cuenta como copia hecha", ajustes.ultimaCopia.first())
    }

    @Test fun guardarYRestaurarDejaUnaCopiaDeLoAnterior() = runBlocking {
        conPeso(14, 78_700)
        val f = archivo(); val vm = vm()
        vm.preparar(null); vm.guardar(Uri.fromFile(f)); vm.fin()
        assertEquals(d(15).toEpochDay(), ajustes.ultimaCopia.first())
        conPeso(15, 78_400)
        vm.abrir(Uri.fromFile(f))
        assertEquals(1, vm.estado.hasta { it.porRestaurar != null && !it.ocupado }.porRestaurar!!.pesos.size)
        vm.confirmar()
        val e = vm.estado.hasta { it.mensaje == "Copia restaurada" }
        assertEquals(listOf(78_700), pesos.pesos().first().map { it.gramos })
        assertEquals(2, copia.leer(previas.leer(e.previas.single())).pesos.size)
        vm.abrirPrevia(e.previas.single())
        assertEquals("y se puede volver a como estaba", 2, vm.estado.hasta { it.porRestaurar != null && !it.ocupado }.porRestaurar!!.pesos.size)
    }

    @Test fun unArchivoEnormeSeRechazaSinLeerloEntero() = runBlocking {
        val f = archivo()
        java.io.RandomAccessFile(f, "rw").use { it.setLength(3_000_000_000) } // no cabe en la memoria: leerlo entero cerraría la app
        val vm = vm()
        vm.abrir(Uri.fromFile(f))
        val e = vm.fin()
        assertEquals("El archivo es demasiado grande para ser una copia de KiloTrazo.", e.mensaje)
        assertTrue(e.esError)
    }

    @Test fun unaCopiaComprimidaQueAlAbrirseEsEnormeSeRechaza() {
        val salida = java.io.ByteArrayOutputStream()
        java.util.zip.GZIPOutputStream(salida).use { z -> val cero = ByteArray(1 shl 20); repeat(200) { z.write(cero) } }
        val error = org.junit.Assert.assertThrows(CopiaInvalida::class.java) { copia.leer(salida.toByteArray()) }
        assertEquals("El archivo es demasiado grande para ser una copia de KiloTrazo.", error.message)
    }

    @Test fun conOtraContrasenaSeExplica() = runBlocking {
        conPeso(15, 78_400)
        val f = archivo(); val vm = vm()
        vm.preparar("clave"); vm.guardar(Uri.fromFile(f)); vm.fin()
        vm.abrir(Uri.fromFile(f)); vm.estado.hasta { it.pideContrasena && !it.ocupado }
        vm.conContrasena("otra")
        assertTrue(vm.estado.hasta { it.esError }.pideContrasena)
        vm.conContrasena("clave")
        assertNotNull(vm.estado.hasta { it.porRestaurar != null }.porRestaurar)
    }
}
