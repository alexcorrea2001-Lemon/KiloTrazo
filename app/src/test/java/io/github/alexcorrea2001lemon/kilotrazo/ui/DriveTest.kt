package io.github.alexcorrea2001lemon.kilotrazo.ui

import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alexcorrea2001lemon.kilotrazo.data.d
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.EstadoDrive
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.NecesitaReconectar
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.PermisoGoogle
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.Recibido
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.ResultadoConexion
import io.github.alexcorrea2001lemon.kilotrazo.data.drive.TipoArchivo
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.DatosPeso
import io.github.alexcorrea2001lemon.kilotrazo.data.repo.ResultadoGuardar
import io.github.alexcorrea2001lemon.kilotrazo.ui.drive.ConflictoUi
import io.github.alexcorrea2001lemon.kilotrazo.ui.drive.DriveUi
import io.github.alexcorrea2001lemon.kilotrazo.ui.drive.DriveViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.drive.resumenDrive
import io.github.alexcorrea2001lemon.kilotrazo.ui.drive.sinCitas
import io.github.alexcorrea2001lemon.kilotrazo.ui.drive.textoRecibido
import io.github.alexcorrea2001lemon.kilotrazo.ui.inicio.InicioViewModel
import io.github.alexcorrea2001lemon.kilotrazo.ui.inicio.avisoDrive
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.IOException
import java.time.LocalTime

/** Google contesta lo que se le diga. */
class PermisoFalso : PermisoGoogle {
    var alConectar: ResultadoConexion = ResultadoConexion.Conectado(null)
    var alVolver: ResultadoConexion = ResultadoConexion.Cancelado
    val pedidos = ArrayList<Pair<String?, Boolean>>()
    override suspend fun conectar(correo: String?, elegirCarpeta: Boolean) = alConectar.also { pedidos += correo to elegirCarpeta }
    override suspend fun resultado(datos: Intent?) = alVolver
    override suspend fun token(correo: String?, renovar: Boolean) = "t"
    override fun olvidar() = Unit
}

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class DriveTest : BaseUi() {
    private val permiso = PermisoFalso()
    private fun crearVm(s: SavedStateHandle = SavedStateHandle()) = crear(DriveViewModel(drive, permiso, ajustes, reloj, s))
    private suspend fun DriveViewModel.listo(cumple: (DriveUi) -> Boolean = { true }) = ui.hasta { !it.cargando && !it.ocupado && cumple(it) }

    @Test fun conectarYGuardar() = runBlocking {
        conPeso(14, 79_000)
        val vm = crearVm()
        assertFalse(vm.listo().e.conectado)
        vm.conectar(elegirCarpeta = false)
        val u = vm.listo { it.e.conectado && it.mensaje != null }
        assertEquals(listOf("Tus datos ya están en tu Drive", "KiloTrazo", "ana@example.com"), listOf(u.mensaje, u.e.carpeta, u.e.cuenta))
        conPeso(15, 78_400); vm.guardarAhora()
        vm.listo { it.mensaje == "Todo guardado" }
        assertEquals(2, nube.filas.size)
        vm.desconectar()
        assertFalse(vm.listo { !it.e.conectado }.esError)
    }

    @Test fun elegirCarpetaAbreGoogleAunqueAndroidCierreLaApp() = runBlocking {
        conPeso(14, 79_000)
        val salud = nube.crear("Salud", TipoArchivo.CARPETA, null)
        val s = SavedStateHandle()
        permiso.alConectar = ResultadoConexion.PideConsentimiento(PendingIntent.getActivity(ctx, 0, Intent(), PendingIntent.FLAG_IMMUTABLE))
        val vm = crearVm(s)
        vm.conectar(elegirCarpeta = true); vm.ventana.hasta { it != null }
        assertEquals(listOf(null to true), permiso.pedidos)
        val otro = crearVm(SavedStateHandle(mapOf("eligiendo_carpeta" to s["eligiendo_carpeta"])))
        permiso.alVolver = ResultadoConexion.Conectado(null)
        otro.respuestaDeGoogle(null)
        assertTrue("ha dado permiso sin tocar ninguna carpeta", otro.listo { it.mensaje != null }.let { it.esError && !it.e.conectado })
        permiso.alVolver = ResultadoConexion.Conectado(salud)
        otro.respuestaDeGoogle(null)
        assertEquals("Salud", otro.listo { it.e.conectado }.e.carpeta)
    }

    @Test fun recuperarEnUnaCuentaSinDatosNoCreaNada() = runBlocking {
        val vm = crearVm(); vm.conectar(elegirCarpeta = false, recuperar = true)
        assertTrue(vm.listo { it.mensaje != null }.let { it.esError && !it.e.conectado && it.mensaje!!.contains("no hay datos") }); assertTrue(nube.archivos.isEmpty())
    }

    @Test fun cancelarNoEsUnError() = runBlocking {
        permiso.alConectar = ResultadoConexion.Cancelado
        val vm = crearVm(); vm.conectar(true)
        val u = vm.listo()
        assertNull(u.mensaje); assertFalse(u.e.conectado)
        permiso.alConectar = ResultadoConexion.Error("No hay conexión."); vm.conectar(true)
        assertEquals("No hay conexión.", vm.listo { it.mensaje != null }.mensaje)
    }

    @Test fun losConflictosSeVenEnLasUnidadesElegidasYSeResuelven() = runBlocking {
        val id = (pesos.guardar(DatosPeso(d(1), LocalTime.of(8, 5), 80_000, "ayunas")) as ResultadoGuardar.Guardado).ids.single()
        val vm = crearVm(); vm.conectar(false); vm.listo { it.e.conectado }
        pesos.guardar(DatosPeso(d(1), LocalTime.of(8, 5), 81_000, "ayunas"), id); nube.aMano { it.removeAt(1) }
        vm.guardarAhora()
        assertNull("no se dice «Todo guardado»", vm.listo { it.e.conflictos == 1 }.mensaje)
        assertEquals(listOf(ConflictoUi(id, listOf("81,0 kg", "1 mar 2030, 8:05", "«ayunas»"), listOf("Borrado"))), vm.conflictos.hasta { it?.size == 1 })
        ajustes.modoDiscreto(true)
        assertEquals("•• kg", vm.conflictos.hasta { it!!.single().movil.first() != "81,0 kg" }!!.single().movil.first())
        vm.resolver(id, conMovil = true)
        assertEquals("al resolver el último se guarda solo", "Todo guardado", vm.listo { it.e.conflictos == 0 && it.mensaje != null }.mensaje)
        assertEquals("81", nube.filas.single()[2])
    }

    @Test fun siFaltanPesosSePregunta() = runBlocking {
        for (n in 1..12) conPeso(n, 80_000)
        val vm = crearVm(); vm.conectar(false); vm.listo { it.e.conectado && it.mensaje != null }
        nube.aMano { f -> repeat(9) { f.removeAt(1) } }
        vm.guardarAhora(); assertNull(vm.listo { it.e.faltan == 9 }.mensaje)
        vm.reponerLosQueFaltan(); vm.listo { it.e.faltan == 0 }
        assertEquals(12, nube.filas.size)
    }

    @Test fun volverAUnaCopia() = runBlocking {
        val a = conPeso(1, 80_000)
        val vm = crearVm(); vm.conectar(false); vm.listo { it.e.conectado && it.mensaje != null }
        pesos.borrar(a); conPeso(2, 70_000)
        vm.verCopias()
        val c = vm.listo { it.copias != null }.copias!!.single()
        vm.volverA(c.id)
        vm.listo { it.mensaje == "El móvil y la hoja están como en esa copia" && it.copias == null }
        assertEquals(80_000, pesos.enFecha(d(1))!!.gramos); assertNull(pesos.enFecha(d(2)))
        nube.antes = { throw IOException() }
        vm.verCopias(); assertTrue(vm.listo { it.mensaje != null && it.esError }.copias == null)
    }

    @Test fun inicioAvisaSoloDeLoImportante() = runBlocking {
        val e = EstadoDrive(cuenta = "a")
        assertNull(avisoDrive(e, 0)); assertNull("un fallo suelto se arregla solo", avisoDrive(e.copy(error = "x"), 2)); assertNull(avisoDrive(EstadoDrive(error = "x"), 9))
        assertEquals("Hace 3 días que no se guarda nada en tu Drive.", avisoDrive(e.copy(error = "x"), 3))
        assertTrue(avisoDrive(e.copy(reconectar = true, error = "x"), 0)!!.contains("permiso"))
        conPeso(1, 80_000); drive.conectar(null)
        val vm = crear(InicioViewModel(pesos, ajustes, drive, reloj))
        assertNull(vm.ui.hasta { !it.cargando && it.ultimo != null }.avisoDrive)
        nube.antes = { throw NecesitaReconectar() }; conPeso(2, 79_000); drive.sincronizar()
        assertTrue(vm.ui.hasta { it.avisoDrive != null }.avisoDrive!!.contains("permiso"))
    }

    @Test fun textos() {
        assertEquals("Fila 3: el peso no se entiende", "Fila 3: el peso «78,,4» no se entiende".sinCitas())
        assertEquals("1 peso nuevo, 2 corregidos, 1 borrado, que está en la papelera", textoRecibido(Recibido(1, 2, 1, 0)))
        assertEquals("3 pesos nuevos", textoRecibido(Recibido(3, 0, 0, 0)))
        assertEquals(listOf("Al día", "Hay cambios por guardar", "Hay cambios por guardar"), listOf(EstadoDrive(cuenta = "a", ultima = 1), EstadoDrive(cuenta = "a"), EstadoDrive(cuenta = "a", ultima = 1, pendiente = true)).map(::resumenDrive))
        assertEquals("Hay algo que tienes que decidir", resumenDrive(EstadoDrive(cuenta = "a", faltan = 3)))
    }
}
